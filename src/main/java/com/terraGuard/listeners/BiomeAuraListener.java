package com.terraGuard.listeners;

import com.terraGuard.TerraGuard;
import com.terraGuard.managers.Claim;
import com.terraGuard.managers.ClaimManager;
import com.terraGuard.utils.Msg;
import org.bukkit.block.Biome;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class BiomeAuraListener implements Listener {

    private final TerraGuard plugin;
    private final ClaimManager claimManager;
    private final Map<UUID, Biome> lastBiome = new HashMap<>();

    public BiomeAuraListener(TerraGuard plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
        startAuraTask();
    }

    private void startAuraTask() {
        if (!plugin.getConfig().getBoolean("biome-auras.enabled", true)) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    Claim claim = claimManager.getClaimAt(player.getLocation());
                    if (claim == null) continue;
                    // Only give effects in player's own claim
                    if (!claim.getOwner().equals(player.getUniqueId())) continue;

                    Biome biome = player.getLocation().getBlock().getBiome();
                    PotionEffectType effect = getEffectForBiome(biome);
                    if (effect == null) continue;

                    int durationTicks = plugin.getConfig().getInt("biome-auras.effect-duration", 5) * 20;
                    player.addPotionEffect(new PotionEffect(effect, durationTicks + 40, 0, true, false, true));

                    // Notify player when they enter a new biome aura
                    Biome prev = lastBiome.get(player.getUniqueId());
                    if (!biome.equals(prev)) {
                        lastBiome.put(player.getUniqueId(), biome);
                        String biomeName = biome.name().replace("_", " ").toLowerCase();
                        String effectName = effect.getName().replace("_", " ").toLowerCase();
                        Msg.send(player, "<dark_green>🌿 <green>The <yellow>" + biomeName
                            + " <green>aura grants you <yellow>" + effectName + "<green>!");
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 60L); // every 3 seconds
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent e) {
        // Only process when leaving a claim entirely (for cleanup)
        if (e.getFrom().getBlock().equals(e.getTo().getBlock())) return;
        Player player = e.getPlayer();
        Claim fromClaim = claimManager.getClaimAt(e.getFrom());
        Claim toClaim = claimManager.getClaimAt(e.getTo());

        // Leaving their claim — clear biome memory
        if (fromClaim != null && fromClaim.getOwner().equals(player.getUniqueId())
                && (toClaim == null || !toClaim.getOwner().equals(player.getUniqueId()))) {
            lastBiome.remove(player.getUniqueId());
        }
    }

    private PotionEffectType getEffectForBiome(Biome biome) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("biome-auras.effects");
        if (section == null) return null;

        String biomeName = biome.name().toLowerCase();
        // Try exact match first
        if (section.contains(biomeName)) {
            return PotionEffectType.getByName(section.getString(biomeName));
        }
        // Try partial matches (e.g. "forest" matches "old_growth_pine_taiga" won't, but "birch_forest" will match "forest")
        for (String key : section.getKeys(false)) {
            if (biomeName.contains(key)) {
                return PotionEffectType.getByName(section.getString(key));
            }
        }
        return null;
    }
}
