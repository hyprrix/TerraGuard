package com.terraGuard;

import com.terraGuard.commands.TerraCommand;
import com.terraGuard.listeners.*;
import com.terraGuard.managers.ClaimManager;
import com.terraGuard.managers.StaffManager;
import org.bukkit.plugin.java.JavaPlugin;

public class TerraGuard extends JavaPlugin {

    private static TerraGuard instance;
    private ClaimManager claimManager;
    private StaffManager staffManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        claimManager = new ClaimManager(this);
        staffManager = new StaffManager(this);

        // Register listeners
        getServer().getPluginManager().registerEvents(new ClaimToolListener(this), this);
        getServer().getPluginManager().registerEvents(new ClaimProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new BiomeAuraListener(this), this);
        getServer().getPluginManager().registerEvents(new EarthStaffListener(this), this);
        getServer().getPluginManager().registerEvents(new ClaimPlantingListener(this), this);

        // Register commands
        getCommand("terra").setExecutor(new TerraCommand(this));
        getCommand("terra").setTabCompleter(new TerraCommand(this));

        // Start schedulers
        claimManager.startPlantingScheduler();

        getLogger().info("§a🌍 TerraGuard has awakened! The earth is protected.");
    }

    @Override
    public void onDisable() {
        if (claimManager != null) {
            claimManager.saveAll();
        }
        getLogger().info("§c🌍 TerraGuard is dormant. The earth sleeps.");
    }

    public static TerraGuard getInstance() {
        return instance;
    }

    public ClaimManager getClaimManager() {
        return claimManager;
    }

    public StaffManager getStaffManager() {
        return staffManager;
    }
}
