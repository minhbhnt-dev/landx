package me.landsx.model;

import me.landsx.LandsX;
import me.landsx.util.Locs;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class LandManager {
    private final LandsX plugin;
    private final File file;
    private final Map<UUID, Land> lands = new LinkedHashMap<>();
    private final Map<ChunkPos, Land> index = new HashMap<>();
    private boolean dirty;

    public LandManager(LandsX plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "lands.yml");
    }

    // ---------- truy vấn ----------
    public Land at(Location l) {
        if (l == null || l.getWorld() == null) return null;
        return index.get(ChunkPos.of(l));
    }

    public Land at(ChunkPos p) { return index.get(p); }
    public Collection<Land> all() { return lands.values(); }

    public Land byName(String name) {
        for (Land l : lands.values()) if (l.name().equalsIgnoreCase(name)) return l;
        return null;
    }

    public List<Land> ownedBy(UUID u) {
        List<Land> out = new ArrayList<>();
        for (Land l : lands.values()) if (l.isOwner(u)) out.add(l);
        return out;
    }

    public List<Land> memberOf(UUID u) {
        List<Land> out = new ArrayList<>();
        for (Land l : lands.values()) if (!l.isOwner(u) && l.isMember(u)) out.add(l);
        return out;
    }

    public List<Land> accessible(UUID u) {
        List<Land> out = ownedBy(u);
        out.addAll(memberOf(u));
        return out;
    }

    public int totalChunks(UUID u) {
        int n = 0;
        for (Land l : ownedBy(u)) n += l.chunks().size();
        return n;
    }

    // ---------- thay đổi ----------
    public Land create(UUID owner, String name, ChunkPos pos) {
        Land l = new Land(UUID.randomUUID(), name, owner);
        for (LandFlag f : LandFlag.values())
            l.flags().put(f, plugin.getConfig().getBoolean("flags-default." + f.name(), f.def()));
        l.chunks().add(pos);
        lands.put(l.id(), l);
        index.put(pos, l);
        dirty = true;
        return l;
    }

    public void claim(Land l, ChunkPos pos) {
        l.chunks().add(pos);
        index.put(pos, l);
        dirty = true;
    }

    public void unclaim(Land l, ChunkPos pos) {
        l.chunks().remove(pos);
        index.remove(pos);
        Location s = l.spawn();
        if (s != null && ChunkPos.of(s).equals(pos)) l.setSpawnRaw(null);
        l.warps().values().removeIf(v -> {
            Location w = Locs.de(v);
            return w != null && ChunkPos.of(w).equals(pos);
        });
        dirty = true;
    }

    public void delete(Land l) {
        for (ChunkPos p : l.chunks()) index.remove(p);
        lands.remove(l.id());
        dirty = true;
    }

    public void markDirty() { dirty = true; }

    // ---------- lưu / tải ----------
    public void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("lands");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            try {
                ConfigurationSection s = root.getConfigurationSection(key);
                Land l = new Land(UUID.fromString(key), s.getString("name"), UUID.fromString(s.getString("owner")));
                for (String c : s.getStringList("chunks")) l.chunks().add(ChunkPos.parse(c));

                ConfigurationSection m = s.getConfigurationSection("members");
                if (m != null) for (String u : m.getKeys(false)) {
                    EnumSet<MemberPerm> set = EnumSet.noneOf(MemberPerm.class);
                    for (String p : m.getStringList(u)) {
                        try { set.add(MemberPerm.valueOf(p)); } catch (IllegalArgumentException ignored) {}
                    }
                    l.members().put(UUID.fromString(u), set);
                }
                ConfigurationSection f = s.getConfigurationSection("flags");
                if (f != null) for (String k : f.getKeys(false)) {
                    try { l.flags().put(LandFlag.valueOf(k), f.getBoolean(k)); } catch (IllegalArgumentException ignored) {}
                }
                ConfigurationSection w = s.getConfigurationSection("warps");
                if (w != null) for (String k : w.getKeys(false)) l.warps().put(k, w.getString(k));
                l.setSpawnRaw(s.getString("spawn"));

                lands.put(l.id(), l);
                for (ChunkPos p : l.chunks()) index.put(p, l);
            } catch (Exception ex) {
                plugin.getLogger().warning("Không đọc được land " + key + ": " + ex.getMessage());
            }
        }
        plugin.getLogger().info("Đã tải " + lands.size() + " land.");
    }

    public void saveIfDirty() { if (dirty) save(); }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Land l : lands.values()) {
            String p = "lands." + l.id();
            y.set(p + ".name", l.name());
            y.set(p + ".owner", l.owner().toString());
            List<String> cs = new ArrayList<>();
            for (ChunkPos c : l.chunks()) cs.add(c.serialize());
            y.set(p + ".chunks", cs);
            for (Map.Entry<UUID, EnumSet<MemberPerm>> en : l.members().entrySet()) {
                List<String> perms = new ArrayList<>();
                for (MemberPerm mp : en.getValue()) perms.add(mp.name());
                y.set(p + ".members." + en.getKey(), perms);
            }
            for (Map.Entry<LandFlag, Boolean> en : l.flags().entrySet()) y.set(p + ".flags." + en.getKey().name(), en.getValue());
            for (Map.Entry<String, String> en : l.warps().entrySet()) y.set(p + ".warps." + en.getKey(), en.getValue());
            if (l.spawnRaw() != null) y.set(p + ".spawn", l.spawnRaw());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().severe("Không lưu được lands.yml: " + e.getMessage());
        }
    }
}
