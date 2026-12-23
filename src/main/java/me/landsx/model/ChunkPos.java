package me.landsx.model;

import org.bukkit.Location;

public record ChunkPos(String world, int x, int z) {
    public static ChunkPos of(Location l) {
        return new ChunkPos(l.getWorld().getName(), l.getBlockX() >> 4, l.getBlockZ() >> 4);
    }

    public ChunkPos offset(int dx, int dz) {
        return new ChunkPos(world, x + dx, z + dz);
    }

    public String serialize() {
        return world + ";" + x + ";" + z;
    }

    public static ChunkPos parse(String s) {
        String[] p = s.split(";");
        return new ChunkPos(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]));
    }
}
