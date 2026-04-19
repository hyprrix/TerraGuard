package com.terraGuard.listeners;

import com.terraGuard.TerraGuard;
import com.terraGuard.managers.Claim;
import com.terraGuard.managers.ClaimManager;
import com.terraGuard.utils.Msg;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.UUID;

public class ClaimToolListener implements Listener {

    private final TerraGuard plugin;
    private final ClaimManager claimManager;

    public ClaimToolListener(TerraGuard plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getItem() == null || e.getItem().getType() != Material.GOLDEN_SHOVEL) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = e.getPlayer();
        if (!player.hasPermission("terraguard.claim")) {
            Msg.error(player, "You don't have permission to claim land.");
            return;
        }

        e.setCancelled(true);
        Location clicked = e.getClickedBlock().getLocation();
        UUID id = player.getUniqueId();
        Location[] sel = claimManager.getSelection(id);

        if (sel == null || sel[0] == null) {
            // First corner
            claimManager.setCorner(id, 0, clicked);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.2f);
            spawnCornerParticles(clicked, player);
            Msg.info(player, "<gold>First corner set at <yellow>" + formatLoc(clicked) + "<gold>. Right-click the second corner.");
        } else {
            // Second corner — attempt to create claim
            claimManager.setCorner(id, 1, clicked);
            Location corner1 = sel[0];
            Location corner2 = clicked;

            if (!corner1.getWorld().equals(corner2.getWorld())) {
                Msg.error(player, "Both corners must be in the same world!");
                claimManager.clearSelection(id);
                return;
            }

            Claim newClaim = new Claim(
                player.getUniqueId(), player.getName(),
                corner1.getWorld().getName(),
                corner1.getBlockX(), corner1.getBlockZ(),
                corner2.getBlockX(), corner2.getBlockZ()
            );

            int area = newClaim.getArea();
            if (area < claimManager.getMinSize()) {
                Msg.error(player, "Claim is too small! Minimum size: <yellow>" + claimManager.getMinSize() + " blocks²<red>. Yours: " + area + ".");
                claimManager.clearSelection(id);
                return;
            }
            if (area > claimManager.getMaxSize()) {
                Msg.error(player, "Claim is too large! Maximum size: <yellow>" + claimManager.getMaxSize() + " blocks²<red>. Yours: " + area + ".");
                claimManager.clearSelection(id);
                return;
            }
            if (claimManager.getClaimCount(player.getUniqueId()) >= claimManager.getMaxClaims()) {
                Msg.error(player, "You've reached your maximum of <yellow>" + claimManager.getMaxClaims() + "<red> claims!");
                claimManager.clearSelection(id);
                return;
            }

            if (!claimManager.addClaim(newClaim)) {
                Msg.error(player, "This area overlaps with an existing claim!");
                claimManager.clearSelection(id);
                return;
            }

            claimManager.clearSelection(id);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 0.8f);
            spawnSuccessParticles(corner1, corner2, player);
            Msg.success(player, "Claim created! <green>(" + area + " blocks²) Use <yellow>/terra info <green>for details.");
        }
    }

    private void spawnCornerParticles(Location loc, Player player) {
        Location center = loc.clone().add(0.5, 1, 0.5);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, center, 15, 0.3, 0.3, 0.3, 0);
    }

    private void spawnSuccessParticles(Location c1, Location c2, Player player) {
        // Outline the 4 corners visually
        for (Location corner : new Location[]{c1, c2,
            new Location(c1.getWorld(), c1.getX(), c1.getY(), c2.getZ()),
            new Location(c1.getWorld(), c2.getX(), c1.getY(), c1.getZ())}) {
            player.getWorld().spawnParticle(Particle.COMPOSTER, corner.clone().add(0.5, 1, 0.5), 20, 0.2, 0.5, 0.2, 0);
        }
    }

    private String formatLoc(Location loc) {
        return loc.getBlockX() + ", " + loc.getBlockZ();
    }
}
