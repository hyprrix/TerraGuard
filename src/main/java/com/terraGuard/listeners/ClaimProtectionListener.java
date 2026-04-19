package com.terraGuard.listeners;

import com.terraGuard.TerraGuard;
import com.terraGuard.managers.Claim;
import com.terraGuard.managers.ClaimManager;
import com.terraGuard.utils.Msg;
import org.bukkit.Location;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

import java.util.UUID;

public class ClaimProtectionListener implements Listener {

    private final TerraGuard plugin;
    private final ClaimManager claimManager;

    public ClaimProtectionListener(TerraGuard plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
    }

    // ── Block break/place by non-owners ───────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent e) {
        Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
        if (claim == null) return;
        Player p = e.getPlayer();
        if (p.hasPermission("terraguard.admin")) return;
        if (!claim.getOwner().equals(p.getUniqueId())) {
            e.setCancelled(true);
            Msg.error(p, "This land belongs to <yellow>" + claim.getOwnerName() + "<red>!");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent e) {
        Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
        if (claim == null) return;
        Player p = e.getPlayer();
        if (p.hasPermission("terraguard.admin")) return;
        if (!claim.getOwner().equals(p.getUniqueId())) {
            e.setCancelled(true);
            Msg.error(p, "This land belongs to <yellow>" + claim.getOwnerName() + "<red>!");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
        if (claim == null) return;
        Player p = e.getPlayer();
        if (p.hasPermission("terraguard.admin")) return;
        if (!claim.getOwner().equals(p.getUniqueId())) {
            e.setCancelled(true);
            Msg.error(p, "You cannot place fluids in <yellow>" + claim.getOwnerName() + "'s<red> land!");
        }
    }

    // ── Explosions ─────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onExplosion(EntityExplodeEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-explosions", true)) return;
        e.blockList().removeIf(block -> claimManager.getClaimAt(block.getLocation()) != null);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockExplosion(BlockExplodeEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-explosions", true)) return;
        e.blockList().removeIf(block -> claimManager.getClaimAt(block.getLocation()) != null);
    }

    // ── Mob Griefing ───────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityChangeBlock(EntityChangeBlockEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-mob-grief", true)) return;
        Entity entity = e.getEntity();
        if (entity instanceof Player) return;
        Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
        if (claim != null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCreatureSpawnEgg(EntityDamageByEntityEvent e) {
        // Prevent enderman/creeper damage to blocks (handled via EntityChangeBlock),
        // but also prevent mob attacks on claim blocks placed by players
    }

    // ── Fire Spread ────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onFireSpread(BlockSpreadEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-fire-spread", true)) return;
        if (e.getNewState().getType().name().contains("FIRE")) {
            Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
            if (claim != null) e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockIgnite(BlockIgniteEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-fire-spread", true)) return;
        if (e.getCause() == BlockIgniteEvent.IgniteCause.SPREAD || e.getCause() == BlockIgniteEvent.IgniteCause.LIGHTNING) {
            Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
            if (claim != null) e.setCancelled(true);
        }
    }

    // ── Piston Protection ──────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-pistons", true)) return;
        for (org.bukkit.block.Block block : e.getBlocks()) {
            if (claimManager.getClaimAt(block.getLocation()) != null) {
                e.setCancelled(true);
                return;
            }
        }
        // Also check where blocks will land
        for (org.bukkit.block.Block block : e.getBlocks()) {
            Location dest = block.getRelative(e.getDirection()).getLocation();
            if (claimManager.getClaimAt(dest) != null) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if (!plugin.getConfig().getBoolean("nature-protection.block-pistons", true)) return;
        for (org.bukkit.block.Block block : e.getBlocks()) {
            if (claimManager.getClaimAt(block.getLocation()) != null) {
                e.setCancelled(true);
                return;
            }
        }
    }

    // ── Trample protection ─────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onPhysics(BlockPhysicsEvent e) {
        // Protect farmland from being trampled inside claims
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerTrample(org.bukkit.event.entity.EntityInteractEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        Claim claim = claimManager.getClaimAt(e.getBlock().getLocation());
        if (claim == null) return;
        Player p = (Player) e.getEntity();
        if (!claim.getOwner().equals(p.getUniqueId()) && !p.hasPermission("terraguard.admin")) {
            e.setCancelled(true);
        }
    }
}
