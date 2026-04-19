package com.terraGuard.commands;

import com.terraGuard.TerraGuard;
import com.terraGuard.managers.Claim;
import com.terraGuard.managers.ClaimManager;
import com.terraGuard.utils.Msg;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public class TerraCommand implements CommandExecutor, TabCompleter {

    private final TerraGuard plugin;
    private final ClaimManager claimManager;

    public TerraCommand(TerraGuard plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help" -> sendHelp(player);
            case "list" -> handleList(player);
            case "info" -> handleInfo(player);
            case "unclaim" -> handleUnclaim(player, args);
            case "staff" -> handleStaff(player);
            case "reload" -> handleReload(player);
            default -> {
                Msg.error(player, "Unknown subcommand. Use <yellow>/terra help<red>.");
            }
        }
        return true;
    }

    private void sendHelp(Player player) {
        Msg.header(player, "TerraGuard Commands");
        player.sendMessage(Msg.parse("  <gold>/terra list <gray>— View all your claims"));
        player.sendMessage(Msg.parse("  <gold>/terra info <gray>— Info about the claim you're standing in"));
        player.sendMessage(Msg.parse("  <gold>/terra unclaim <id> <gray>— Remove a claim by ID"));
        player.sendMessage(Msg.parse("  <gold>/terra staff <gray>— Get the Earth Staff item"));
        player.sendMessage(Msg.parse("  <gold>/terra help <gray>— Show this menu"));
        Msg.divider(player);
        player.sendMessage(Msg.parse("  <green>🌾 <gray>Right-click with a <yellow>Golden Shovel <gray>to claim land."));
        player.sendMessage(Msg.parse("  <green>⚡ <gray>Right-click dirt/grass with <yellow>Earth Staff <gray>to quake!"));
        Msg.divider(player);
    }

    private void handleList(Player player) {
        List<Claim> claims = claimManager.getClaimsFor(player.getUniqueId());
        Msg.header(player, "Your Claims (" + claims.size() + "/" + claimManager.getMaxClaims() + ")");

        if (claims.isEmpty()) {
            player.sendMessage(Msg.parse("  <gray>You have no claims yet. Use a <yellow>Golden Shovel <gray>to claim!"));
        } else {
            for (int i = 0; i < claims.size(); i++) {
                Claim c = claims.get(i);
                player.sendMessage(Msg.parse("  <yellow>#" + (i + 1) + " <white>World: <green>" + c.getWorld()
                    + " <white>| Pos: <green>(" + c.getMinX() + ", " + c.getMinZ() + ") → (" + c.getMaxX() + ", " + c.getMaxZ() + ")"
                    + " <white>| Size: <green>" + c.getArea() + " <white>| 🌱 <green>" + c.getGrowthCount() + " growths"));
                player.sendMessage(Msg.parse("    <gray>ID: <white>" + c.getId()));
            }
        }
        Msg.divider(player);
    }

    private void handleInfo(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation());
        if (claim == null) {
            Msg.warn(player, "You're not standing in any claim.");
            return;
        }

        boolean isOwner = claim.getOwner().equals(player.getUniqueId());
        Msg.header(player, "Claim Info");
        player.sendMessage(Msg.parse("  <gold>Owner: <green>" + claim.getOwnerName() + (isOwner ? " <yellow>(you)" : "")));
        player.sendMessage(Msg.parse("  <gold>World: <white>" + claim.getWorld()));
        player.sendMessage(Msg.parse("  <gold>Area: <white>" + claim.getArea() + " blocks²"));
        player.sendMessage(Msg.parse("  <gold>Corners: <white>(" + claim.getMinX() + ", " + claim.getMinZ() + ") → ("
            + claim.getMaxX() + ", " + claim.getMaxZ() + ")"));
        player.sendMessage(Msg.parse("  <gold>🌱 Growths: <green>" + claim.getGrowthCount()));
        player.sendMessage(Msg.parse("  <gold>ID: <gray>" + claim.getId()));
        Msg.divider(player);
    }

    private void handleUnclaim(Player player, String[] args) {
        if (args.length < 2) {
            // Try to unclaim whatever they're standing in
            Claim standing = claimManager.getClaimAt(player.getLocation());
            if (standing == null) {
                Msg.error(player, "You're not in a claim. Use <yellow>/terra unclaim <id><red> or stand inside one.");
                return;
            }
            if (!standing.getOwner().equals(player.getUniqueId()) && !player.hasPermission("terraguard.admin")) {
                Msg.error(player, "You don't own this claim!");
                return;
            }
            boolean removed = player.hasPermission("terraguard.admin")
                ? claimManager.removeClaimAdmin(standing.getId())
                : claimManager.removeClaim(standing.getId(), player.getUniqueId());

            if (removed) {
                Msg.success(player, "Claim removed successfully.");
            } else {
                Msg.error(player, "Could not remove claim.");
            }
            return;
        }

        String id = args[1];
        boolean isAdmin = player.hasPermission("terraguard.admin");
        boolean removed = isAdmin ? claimManager.removeClaimAdmin(id) : claimManager.removeClaim(id, player.getUniqueId());

        if (removed) {
            Msg.success(player, "Claim <yellow>" + id + " <green>removed.");
        } else {
            Msg.error(player, "No claim found with that ID, or it's not yours. Use <yellow>/terra list<red>.");
        }
    }

    private void handleStaff(Player player) {
        if (!player.hasPermission("terraguard.staff")) {
            Msg.error(player, "You don't have permission to obtain the Earth Staff.");
            return;
        }
        player.getInventory().addItem(plugin.getStaffManager().createEarthStaff());
        Msg.success(player, "<gold>⚡ The Earth Staff has been placed in your inventory!");
        player.sendMessage(Msg.parse("  <gray>Right-click dirt or grass to unleash a shockwave."));
    }

    private void handleReload(Player player) {
        if (!player.hasPermission("terraguard.admin")) {
            Msg.error(player, "You don't have permission to reload.");
            return;
        }
        plugin.reloadConfig();
        Msg.success(player, "Config reloaded.");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("help", "list", "info", "unclaim", "staff");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("unclaim") && sender instanceof Player player) {
            return claimManager.getClaimsFor(player.getUniqueId())
                .stream().map(Claim::getId).toList();
        }
        return List.of();
    }
}
