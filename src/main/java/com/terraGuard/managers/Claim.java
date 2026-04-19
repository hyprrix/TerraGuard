package com.terraGuard.managers;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

public class Claim {

    private final UUID owner;
    private final String ownerName;
    private final String world;
    private final int minX, minZ, maxX, maxZ;
    private final String id;
    private int growthCount;

    public Claim(UUID owner, String ownerName, String world, int x1, int z1, int x2, int z2) {
        this.owner = owner;
        this.ownerName = ownerName;
        this.world = world;
        this.minX = Math.min(x1, x2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxZ = Math.max(z1, z2);
        this.id = owner.toString() + "-" + System.currentTimeMillis();
        this.growthCount = 0;
    }

    public Claim(UUID owner, String ownerName, String world, int minX, int minZ, int maxX, int maxZ, String id, int growthCount) {
        this.owner = owner;
        this.ownerName = ownerName;
        this.world = world;
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxZ = maxZ;
        this.id = id;
        this.growthCount = growthCount;
    }

    public boolean contains(Location loc) {
        if (!loc.getWorld().getName().equals(world)) return false;
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public boolean overlaps(Claim other) {
        if (!other.world.equals(this.world)) return false;
        return this.minX <= other.maxX && this.maxX >= other.minX
            && this.minZ <= other.maxZ && this.maxZ >= other.minZ;
    }

    public int getArea() {
        return (maxX - minX + 1) * (maxZ - minZ + 1);
    }

    public Location getCenter(World w) {
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        int cy = w.getHighestBlockYAt(cx, cz);
        return new Location(w, cx, cy, cz);
    }

    public UUID getOwner() { return owner; }
    public String getOwnerName() { return ownerName; }
    public String getWorld() { return world; }
    public int getMinX() { return minX; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxZ() { return maxZ; }
    public String getId() { return id; }
    public int getGrowthCount() { return growthCount; }
    public void incrementGrowth() { growthCount++; }

    public String toStorageString() {
        return owner + "," + ownerName + "," + world + "," + minX + "," + minZ + "," + maxX + "," + maxZ + "," + id + "," + growthCount;
    }

    public static Claim fromStorageString(String s) {
        String[] p = s.split(",", 9);
        if (p.length < 9) return null;
        try {
            return new Claim(
                UUID.fromString(p[0]), p[1], p[2],
                Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                Integer.parseInt(p[5]), Integer.parseInt(p[6]),
                p[7], Integer.parseInt(p[8])
            );
        } catch (Exception e) {
            return null;
        }
    }
}
