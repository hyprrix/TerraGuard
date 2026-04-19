package com.terraGuard.listeners;

import com.terraGuard.TerraGuard;
import org.bukkit.event.Listener;

/**
 * Placeholder listener for future chunk-load-based planting hooks.
 * Actual planting is handled by the scheduler in ClaimManager.
 */
public class ClaimPlantingListener implements Listener {

    private final TerraGuard plugin;

    public ClaimPlantingListener(TerraGuard plugin) {
        this.plugin = plugin;
    }
}
