package me.landsx.model;

import me.landsx.util.Locs;
import org.bukkit.Location;

import java.util.*;

public class Land {
    private final UUID id;
    private String name;
    private final UUID owner;
    private final Set<ChunkPos> chunks = new LinkedHashSet<>();
    private final Map<UUID, EnumSet<MemberPerm>> members = new LinkedHashMap<>();
    private final EnumMap<LandFlag, Boolean> flags = new EnumMap<>(LandFlag.class);
    private final Map<String, String> warps = new LinkedHashMap<>();
    private String spawn;

    public Land(UUID id, String name, UUID owner) {
        this.id = id;
        this.name = name;
        this.owner = owner;
    }

    public UUID id() { return id; }
    public String name() { return name; }
    public void setName(String n) { this.name = n; }
    public UUID owner() { return owner; }
    public Set<ChunkPos> chunks() { return chunks; }
    public Map<UUID, EnumSet<MemberPerm>> members() { return members; }
    public EnumMap<LandFlag, Boolean> flags() { return flags; }
    public Map<String, String> warps() { return warps; }
    public String spawnRaw() { return spawn; }
    public void setSpawnRaw(String s) { this.spawn = s; }

    public Location spawn() { return spawn == null ? null : Locs.de(spawn); }
    public Location warp(String n) {
        String raw = warps.get(n);
        return raw == null ? null : Locs.de(raw);
    }

    public boolean isOwner(UUID u) { return owner.equals(u); }
    public boolean isMember(UUID u) { return members.containsKey(u); }
    public boolean hasAccess(UUID u) { return isOwner(u) || isMember(u); }

    public boolean hasPerm(UUID u, MemberPerm p) {
        if (isOwner(u)) return true;
        EnumSet<MemberPerm> s = members.get(u);
        return s != null && s.contains(p);
    }

    public boolean flag(LandFlag f) {
        return flags.getOrDefault(f, f.def());
    }
}
