package com.terraGuard.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class StaffManager {

    private final com.terraGuard.TerraGuard plugin;
    private final NamespacedKey staffKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public StaffManager(com.terraGuard.TerraGuard plugin) {
        this.plugin = plugin;
        this.staffKey = new NamespacedKey(plugin, "earth_staff");
    }

    public ItemStack createEarthStaff() {
        ItemStack staff = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = staff.getItemMeta();

        meta.displayName(Component.text("⚡ Earth Staff")
            .color(NamedTextColor.GOLD)
            .decorate(TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("The power of the earth flows within.")
            .color(NamedTextColor.GREEN)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Right-click dirt or grass")
            .color(NamedTextColor.YELLOW)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("to unleash an earthquake shockwave!")
            .color(NamedTextColor.YELLOW)
            .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Cooldown: " + plugin.getConfig().getInt("earth-staff.cooldown", 10) + "s")
            .color(NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));

        meta.lore(lore);
        meta.getPersistentDataContainer().set(staffKey, PersistentDataType.BYTE, (byte) 1);
        staff.setItemMeta(meta);
        return staff;
    }

    public boolean isEarthStaff(ItemStack item) {
        if (item == null || item.getType() != Material.BLAZE_ROD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(staffKey, PersistentDataType.BYTE);
    }

    public boolean isOnCooldown(UUID playerId) {
        long cooldownMs = plugin.getConfig().getInt("earth-staff.cooldown", 10) * 1000L;
        Long last = cooldowns.get(playerId);
        if (last == null) return false;
        return System.currentTimeMillis() - last < cooldownMs;
    }

    public long getRemainingCooldown(UUID playerId) {
        long cooldownMs = plugin.getConfig().getInt("earth-staff.cooldown", 10) * 1000L;
        Long last = cooldowns.get(playerId);
        if (last == null) return 0;
        long remaining = cooldownMs - (System.currentTimeMillis() - last);
        return Math.max(0, remaining / 1000);
    }

    public void setCooldown(UUID playerId) {
        cooldowns.put(playerId, System.currentTimeMillis());
    }
}
