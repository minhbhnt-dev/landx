package me.landsx;

import me.landsx.model.*;
import me.landsx.util.Locs;
import me.landsx.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

/** Toàn bộ logic nghiệp vụ, dùng chung cho lệnh và GUI. */
public class LandActions {
    private final LandsX pl;

    public LandActions(LandsX pl) { this.pl = pl; }

    private FileConfiguration cfg() { return pl.getConfig(); }

    public boolean canManage(Player p, Land l) { return l.isOwner(p.getUniqueId()) || p.hasPermission("landsx.admin"); }
    public boolean canAccess(Player p, Land l) { return l.hasAccess(p.getUniqueId()) || p.hasPermission("landsx.admin"); }

    public double nextChunkPrice(int currentSize) {
        int free = cfg().getInt("economy.free-chunks", 1);
        if (currentSize < free) return 0;
        return cfg().getDouble("economy.chunk-base-price", 0) + (currentSize - free) * cfg().getDouble("economy.chunk-price-increase", 0);
    }

    /** Land đang đứng (nếu quản lý được) hoặc land duy nhất người chơi sở hữu. */
    public Land resolve(Player p) {
        Land here = pl.lands().at(p.getLocation());
        if (here != null && canManage(p, here)) return here;
        List<Land> own = pl.lands().ownedBy(p.getUniqueId());
        return own.size() == 1 ? own.get(0) : null;
    }

    private boolean charge(Player p, double price) {
        if (price <= 0 || p.hasPermission("landsx.bypass")) return true;
        EconomyHook e = pl.economy();
        if (!e.available()) { Msg.send(p, "&cServer chưa có plugin kinh tế (Vault)."); return false; }
        if (!e.withdraw(p, price)) { Msg.send(p, "&cBạn cần &f" + e.fmt(price) + "&c."); return false; }
        Msg.send(p, "Đã trừ &f" + e.fmt(price) + "&7.");
        return true;
    }

    private boolean worldDisabled(Player p) {
        if (cfg().getStringList("disabled-worlds").contains(p.getWorld().getName())) {
            Msg.send(p, "&cKhông thể dùng land ở thế giới này.");
            return true;
        }
        return false;
    }

    // ---------- Create / Claim / Unclaim / Delete ----------
    public void create(Player p, String name) {
        LandManager lm = pl.lands();
        if (worldDisabled(p)) return;
        if (!name.matches("[\\p{L}\\p{N}_-]{3,16}")) { Msg.send(p, "&cTên phải 3-16 ký tự (chữ, số, _ hoặc -)."); return; }
        if (lm.byName(name) != null) { Msg.send(p, "&cTên land đã tồn tại."); return; }
        if (!p.hasPermission("landsx.bypass") && lm.ownedBy(p.getUniqueId()).size() >= cfg().getInt("max-lands-per-player", 3)) {
            Msg.send(p, "&cBạn đã đạt số land tối đa.");
            return;
        }
        ChunkPos pos = ChunkPos.of(p.getLocation());
        Land at = lm.at(pos);
        if (at != null) { Msg.send(p, "&cChunk này đã thuộc land &f" + at.name() + "&c."); return; }
        if (!charge(p, cfg().getDouble("economy.create-price", 0))) return;
        Land l = lm.create(p.getUniqueId(), name, pos);
        l.setSpawnRaw(Locs.ser(p.getLocation()));
        Msg.send(p, "&aĐã tạo land &f" + l.name() + "&a. Dùng &f/land&a để quản lý.");
    }

    public void claim(Player p, Land l) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        if (worldDisabled(p)) return;
        ChunkPos pos = ChunkPos.of(p.getLocation());
        Land at = pl.lands().at(pos);
        if (at == l) { Msg.send(p, "&cChunk này đã thuộc land của bạn."); return; }
        if (at != null) { Msg.send(p, "&cChunk này đã thuộc land &f" + at.name() + "&c."); return; }
        if (l.chunks().size() >= cfg().getInt("max-chunks-per-land", 50) && !p.hasPermission("landsx.bypass")) {
            Msg.send(p, "&cLand đã đạt số chunk tối đa.");
            return;
        }
        if (cfg().getBoolean("require-adjacent", true) && !adjacent(l, pos)) {
            Msg.send(p, "&cChunk phải liền kề với chunk có sẵn của land.");
            return;
        }
        if (!charge(p, nextChunkPrice(l.chunks().size()))) return;
        pl.lands().claim(l, pos);
        Msg.send(p, "&aĐã claim chunk &f(" + pos.x() + ", " + pos.z() + ")&a. Tổng: &f" + l.chunks().size() + " chunk.");
    }

    private boolean adjacent(Land l, ChunkPos pos) {
        return l.chunks().contains(pos.offset(1, 0)) || l.chunks().contains(pos.offset(-1, 0))
                || l.chunks().contains(pos.offset(0, 1)) || l.chunks().contains(pos.offset(0, -1));
    }

    public void unclaim(Player p, Land l) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        ChunkPos pos = ChunkPos.of(p.getLocation());
        if (pl.lands().at(pos) != l) { Msg.send(p, "&cBạn phải đứng trong chunk của land để unclaim."); return; }
        if (l.chunks().size() <= 1) { Msg.send(p, "&cĐây là chunk cuối. Hãy dùng xóa land."); return; }
        double refund = nextChunkPrice(l.chunks().size() - 1) * cfg().getDouble("economy.unclaim-refund-percent", 0) / 100.0;
        pl.lands().unclaim(l, pos);
        if (refund > 0 && pl.economy().available()) {
            pl.economy().deposit(p, refund);
            Msg.send(p, "&aĐã unclaim chunk, hoàn &f" + pl.economy().fmt(refund) + "&a.");
        } else {
            Msg.send(p, "&aĐã unclaim chunk.");
        }
    }

    public void delete(Player p, Land l) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        pl.lands().delete(l);
        Msg.send(p, "&aĐã xóa land &f" + l.name() + "&a.");
    }

    public void rename(Player p, Land l, String name) {
        if (!canManage(p, l)) return;
        if (!name.matches("[\\p{L}\\p{N}_-]{3,16}")) { Msg.send(p, "&cTên phải 3-16 ký tự (chữ, số, _ hoặc -)."); return; }
        Land other = pl.lands().byName(name);
        if (other != null && other != l) { Msg.send(p, "&cTên land đã tồn tại."); return; }
        l.setName(name);
        pl.lands().markDirty();
        Msg.send(p, "&aĐã đổi tên thành &f" + name + "&a.");
    }

    // ---------- Trust / Untrust ----------
    public void trust(Player p, Land l, String name) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        OfflinePlayer t = Bukkit.getOfflinePlayer(name);
        if (!t.isOnline() && !t.hasPlayedBefore()) { Msg.send(p, "&cKhông tìm thấy người chơi &f" + name + "&c."); return; }
        if (l.isOwner(t.getUniqueId())) { Msg.send(p, "&cĐó là chủ land."); return; }
        if (l.isMember(t.getUniqueId())) { Msg.send(p, "&cNgười này đã được trust."); return; }
        l.members().put(t.getUniqueId(), EnumSet.allOf(MemberPerm.class));
        pl.lands().markDirty();
        Msg.send(p, "&aĐã trust &f" + name + "&a vào land &f" + l.name() + "&a.");
        Player tp = t.getPlayer();
        if (tp != null) Msg.send(tp, "&aBạn được trust vào land &f" + l.name() + "&a của &f" + p.getName() + "&a.");
    }

    public void untrust(Player p, Land l, UUID target) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        if (l.members().remove(target) == null) { Msg.send(p, "&cNgười này chưa được trust."); return; }
        pl.lands().markDirty();
        Msg.send(p, "&aĐã thu hồi quyền của &f" + Msg.name(target) + "&a.");
        Player tp = Bukkit.getPlayer(target);
        if (tp != null) Msg.send(tp, "&cBạn đã bị thu hồi quyền ở land &f" + l.name() + "&c.");
    }

    // ---------- Spawn / Warp / Teleport ----------
    public void setSpawn(Player p, Land l) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        if (pl.lands().at(p.getLocation()) != l) { Msg.send(p, "&cBạn phải đứng trong land."); return; }
        l.setSpawnRaw(Locs.ser(p.getLocation()));
        pl.lands().markDirty();
        Msg.send(p, "&aĐã đặt điểm teleport của land.");
    }

    public void addWarp(Player p, Land l, String name) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        if (pl.lands().at(p.getLocation()) != l) { Msg.send(p, "&cBạn phải đứng trong land để tạo warp."); return; }
        if (!name.matches("[A-Za-z0-9_-]{1,16}")) { Msg.send(p, "&cTên warp 1-16 ký tự (A-Z, 0-9, _ hoặc -)."); return; }
        if (!l.warps().containsKey(name) && l.warps().size() >= cfg().getInt("max-warps-per-land", 5)) {
            Msg.send(p, "&cLand đã đạt số warp tối đa.");
            return;
        }
        l.warps().put(name, Locs.ser(p.getLocation()));
        pl.lands().markDirty();
        Msg.send(p, "&aĐã tạo warp &f" + name + "&a.");
    }

    public void delWarp(Player p, Land l, String name) {
        if (!canManage(p, l)) { Msg.send(p, "&cBạn không phải chủ land này."); return; }
        if (l.warps().remove(name) == null) { Msg.send(p, "&cKhông có warp &f" + name + "&c."); return; }
        pl.lands().markDirty();
        Msg.send(p, "&aĐã xóa warp &f" + name + "&a.");
    }

    public void teleport(Player p, Land l, String warp) {
        if (!canAccess(p, l)) { Msg.send(p, "&cBạn không có quyền teleport tới land này."); return; }
        Location dest = warp == null ? l.spawn() : l.warp(warp);
        if (dest == null && warp != null) { Msg.send(p, "&cKhông có warp &f" + warp + "&c."); return; }
        if (dest == null) dest = center(l);
        if (dest == null) { Msg.send(p, "&cKhông tìm thấy vị trí để teleport."); return; }
        final Location target = dest;
        int delay = cfg().getInt("teleport-delay", 3);
        if (delay <= 0 || p.hasPermission("landsx.bypass")) {
            p.teleport(target);
            Msg.send(p, "&aĐã teleport tới &f" + l.name() + "&a.");
            return;
        }
        final Location start = p.getLocation();
        Msg.send(p, "&7Teleport sau &f" + delay + "s&7, đừng di chuyển...");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            Location now = p.getLocation();
            if (Objects.equals(now.getWorld(), start.getWorld()) && now.distanceSquared(start) < 1.0) {
                p.teleport(target);
                Msg.send(p, "&aĐã teleport tới &f" + l.name() + "&a.");
            } else {
                Msg.send(p, "&cTeleport bị hủy vì bạn di chuyển.");
            }
        }, delay * 20L);
    }

    private Location center(Land l) {
        if (l.chunks().isEmpty()) return null;
        ChunkPos c = l.chunks().iterator().next();
        World w = Bukkit.getWorld(c.world());
        if (w == null) return null;
        int x = c.x() * 16 + 8, z = c.z() * 16 + 8;
        return new Location(w, x + 0.5, w.getHighestBlockYAt(x, z) + 1, z + 0.5);
    }

    // ---------- Land Map ----------
    public void sendMap(Player p) {
        LandManager lm = pl.lands();
        ChunkPos c = ChunkPos.of(p.getLocation());
        UUID u = p.getUniqueId();
        Set<String> near = new LinkedHashSet<>();
        p.sendMessage(Msg.c("&8&m        &r &6Land Map &8(&7chunk " + c.x() + ", " + c.z() + "&8) &8&m        "));
        for (int dz = -4; dz <= 4; dz++) {
            StringBuilder sb = new StringBuilder();
            for (int dx = -9; dx <= 9; dx++) {
                Land l = lm.at(c.offset(dx, dz));
                String col;
                if (l == null) col = "&7";
                else {
                    near.add(l.name());
                    col = l.isOwner(u) ? "&a" : l.isMember(u) ? "&b" : "&c";
                }
                boolean me = dx == 0 && dz == 0;
                if (me && l == null) col = "&f";
                sb.append(col).append(me ? "✚" : "■");
            }
            p.sendMessage(Msg.c(sb.toString()));
        }
        p.sendMessage(Msg.c("&a■ &7của bạn  &b■ &7được trust  &c■ &7người khác  &7■ trống  &f✚ &7bạn"));
        if (!near.isEmpty()) p.sendMessage(Msg.c("&7Lands gần đây: &f" + String.join("&7, &f", near)));
    }
}
