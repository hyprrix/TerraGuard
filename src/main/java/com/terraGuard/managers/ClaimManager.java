package com.terraGuard.managers;

import com.terraGuard.TerraGuard;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.*;
import java.util.*;

public class ClaimManager {

    private final TerraGuard plugin;
    private final List<Claim> claims = new ArrayList<>();
    private final Map<UUID, Location[]> pendingSelections = new HashMap<>();
    private final File claimsFile;

    // Trees and flowers that can be planted
    private static final TreeType[] TREES = {
        TreeType.TREE, TreeType.BIG_TREE, TreeType.BIRCH, TreeType.TALL_BIRCH,
        TreeType.JUNGLE, TreeType.ACACIA, TreeType.DARK_OAK
    };
    private static final Material[] FLOWERS = {
        Material.POPPY, Material.DANDELION, Material.BLUE_ORCHID,
        Material.ALLIUM, Material.AZURE_BLUET, Material.OXEYE_DAISY,
        Material.CORNFLOWER, Material.LILY_OF_THE_VALLEY
    };

    public ClaimManager(TerraGuard plugin) {
        this.plugin = plugin;
        this.claimsFile = new File(plugin.getDataFolder(), "claims.dat");
        plugin.getDataFolder().mkdirs();
        loadClaims();
    }

    // ── Selection ──────────────────────────────────────────────────────────────

    public void setCorner(UUID playerId, int corner, Location loc) {
        Location[] sel = pendingSelections.computeIfAbsent(playerId, k -> new Location[2]);
        sel[corner] = loc;
    }

    public Location[] getSelection(UUID playerId) {
        return pendingSelections.get(playerId);
    }

    public void clearSelection(UUID playerId) {
        pendingSelections.remove(playerId);
    }

    // ── Claims ─────────────────────────────────────────────────────────────────

    public boolean addClaim(Claim claim) {
        for (Claim existing : claims) {
            if (claim.overlaps(existing)) return false;
        }
        claims.add(claim);
        saveClaims();
        return true;
    }

    public Claim getClaimAt(Location loc) {
        for (Claim c : claims) {
            if (c.contains(loc)) return c;
        }
        return null;
    }

    public List<Claim> getClaimsFor(UUID owner) {
        List<Claim> result = new ArrayList<>();
        for (Claim c : claims) {
            if (c.getOwner().equals(owner)) result.add(c);
        }
        return result;
    }

    public boolean removeClaim(String id, UUID owner) {
        Iterator<Claim> it = claims.iterator();
        while (it.hasNext()) {
            Claim c = it.next();
            if (c.getId().equals(id) && c.getOwner().equals(owner)) {
                it.remove();
                saveClaims();
                return true;
            }
        }
        return false;
    }

    public boolean removeClaimAdmin(String id) {
        Iterator<Claim> it = claims.iterator();
        while (it.hasNext()) {
            Claim c = it.next();
            if (c.getId().equals(id)) {
                it.remove();
                saveClaims();
                return true;
            }
        }
        return false;
    }

    public int getClaimCount(UUID owner) {
        return (int) claims.stream().filter(c -> c.getOwner().equals(owner)).count();
    }

    public int getMaxClaims() {
        return plugin.getConfig().getInt("claims.max-claims-per-player", 5);
    }

    public int getMinSize() {
        return plugin.getConfig().getInt("claims.min-claim-size", 25);
    }

    public int getMaxSize() {
        return plugin.getConfig().getInt("claims.max-claim-size", 10000);
    }

    // ── Planting Scheduler ─────────────────────────────────────────────────────

    public void startPlantingScheduler() {
        if (!plugin.getConfig().getBoolean("claim-planting.enabled", true)) return;

        long intervalTicks = plugin.getConfig().getLong("claim-planting.interval-minutes", 5) * 60 * 20L;

        new BukkitRunnable() {
            @Override
            public void run() {
                growNature();
            }
        }.runTaskTimer(plugin, intervalTicks, intervalTicks);
    }

    private void growNature() {
        double chance = plugin.getConfig().getDouble("claim-planting.growth-chance", 0.35);
        int maxGrowths = plugin.getConfig().getInt("claim-planting.max-growths-per-claim", 15);
        Random rand = new Random();

        for (Claim claim : claims) {
            if (claim.getGrowthCount() >= maxGrowths) continue;
            if (rand.nextDouble() > chance) continue;

            World world = plugin.getServer().getWorld(claim.getWorld());
            if (world == null) continue;

            // Pick random spot inside claim
            int x = claim.getMinX() + rand.nextInt(claim.getMaxX() - claim.getMinX() + 1);
            int z = claim.getMinZ() + rand.nextInt(claim.getMaxZ() - claim.getMinZ() + 1);
            int y = world.getHighestBlockYAt(x, z);
            Location loc = new Location(world, x, y, z);

            Material ground = world.getBlockAt(x, y - 1, z).getType();
            Material surface = world.getBlockAt(x, y, z).getType();
            if (surface != Material.AIR) continue;

            boolean isGrass = ground == Material.GRASS_BLOCK || ground == Material.DIRT || ground == Material.PODZOL;
            if (!isGrass) continue;

            if (rand.nextBoolean()) {
                // Plant a flower
                Material flower = FLOWERS[rand.nextInt(FLOWERS.length)];
                world.getBlockAt(x, y, z).setType(flower);
            } else {
                // Plant a tree (needs 3+ blocks headroom)
                if (y + 6 < world.getMaxHeight()) {
                    TreeType tree = TREES[rand.nextInt(TREES.length)];
                    world.generateTree(loc, tree);
                }
            }
            claim.incrementGrowth();
        }
        saveClaims();
    }

    // ── Persistence ────────────────────────────────────────────────────────────

    private void loadClaims() {
        if (!claimsFile.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(claimsFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                Claim c = Claim.fromStorageString(line);
                if (c != null) claims.add(c);
            }
            plugin.getLogger().info("Loaded " + claims.size() + " claims.");
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to load claims: " + e.getMessage());
        }
    }

    public void saveClaims() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(claimsFile))) {
            pw.println("# TerraGuard Claims — do not edit manually");
            for (Claim c : claims) pw.println(c.toStorageString());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save claims: " + e.getMessage());
        }
    }

    public void saveAll() {
        saveClaims();
    }
}
