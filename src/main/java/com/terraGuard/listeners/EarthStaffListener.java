package com.terraGuard.listeners;

import com.terraGuard.TerraGuard;
import com.terraGuard.managers.StaffManager;
import com.terraGuard.utils.Msg;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Set;

public class EarthStaffListener implements Listener {

    private final TerraGuard plugin;
    private final StaffManager staffManager;

    private static final Set<Material> EARTH_BLOCKS = Set.of(
        Material.GRASS_BLOCK, Material.DIRT, Material.COARSE_DIRT,
        Material.ROOTED_DIRT, Material.PODZOL, Material.MUD,
        Material.MUDDY_MANGROVE_ROOTS, Material.MYCELIUM,
        Material.FARMLAND, Material.DIRT_PATH
    );

    public EarthStaffListener(TerraGuard plugin) {
        this.plugin = plugin;
        this.staffManager = plugin.getStaffManager();
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (!staffManager.isEarthStaff(e.getItem())) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = e.getPlayer();
        e.setCancelled(true);

        if (!EARTH_BLOCKS.contains(e.getClickedBlock().getType())) {
            Msg.warn(player, "The earth staff only responds to dirt and grass blocks.");
            return;
        }

        if (staffManager.isOnCooldown(player.getUniqueId())) {
            long remaining = staffManager.getRemainingCooldown(player.getUniqueId());
            Msg.warn(player, "The earth is still trembling... <yellow>" + remaining + "s<yellow> remaining.");
            return;
        }

        staffManager.setCooldown(player.getUniqueId());
        triggerShockwave(player, e.getClickedBlock().getLocation());
    }

    private void triggerShockwave(Player caster, Location epicentre) {
        int radius = plugin.getConfig().getInt("earth-staff.shockwave-radius", 5);
        double power = plugin.getConfig().getDouble("earth-staff.launch-power", 0.8);
        int particleCount = plugin.getConfig().getInt("earth-staff.particles", 60);

        World world = epicentre.getWorld();

        // Earth rumble sound + particles
        world.playSound(epicentre, Sound.ENTITY_RAVAGER_ROAR, 1.5f, 0.5f);
        world.playSound(epicentre, Sound.BLOCK_STONE_BREAK, 2f, 0.3f);
        world.playSound(epicentre, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);

        // Expanding ring of particles
        new BukkitRunnable() {
            int tick = 0;
            final int maxTicks = 10;

            @Override
            public void run() {
                if (tick > maxTicks) { cancel(); return; }
                double currentRadius = (double) tick / maxTicks * radius;
                int steps = (int)(currentRadius * 8) + 8;
                for (int i = 0; i < steps; i++) {
                    double angle = 2 * Math.PI * i / steps;
                    double px = epicentre.getX() + currentRadius * Math.cos(angle);
                    double pz = epicentre.getZ() + currentRadius * Math.sin(angle);
                    int py = world.getHighestBlockYAt((int) px, (int) pz);
                    Location pLoc = new Location(world, px, py + 0.1, pz);
                    world.spawnParticle(Particle.BLOCK, pLoc, 4, 0.1, 0.2, 0.1, 0,
                        world.getBlockAt((int)px, py, (int)pz).getBlockData());
                    world.spawnParticle(Particle.SMOKE, pLoc, 2, 0.1, 0.3, 0.1, 0.05);
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 2L);

        // Launch entities
        Location center = epicentre.clone().add(0.5, 1, 0.5);
        for (Entity entity : world.getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof LivingEntity)) continue;
            if (entity.equals(caster)) continue;

            Vector direction = entity.getLocation().toVector().subtract(center.toVector()).normalize();
            direction.setY(0.6); // arc upward
            direction.multiply(power);
            entity.setVelocity(direction);

            if (entity instanceof Player target) {
                Msg.send(target, "<red>⚡ The earth shook beneath you!");
            }
        }

        Msg.success(caster, "<yellow>⚡ Earthquake unleashed!");
    }
}
