package me.landsx.command;

import me.landsx.LandActions;
import me.landsx.LandsX;
import me.landsx.gui.Menus;
import me.landsx.model.Land;
import me.landsx.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class LandCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBS = List.of("help", "create", "claim", "unclaim", "delete", "trust", "untrust",
            "tp", "setspawn", "warp", "setwarp", "delwarp", "map", "settings", "manage", "info", "rename", "reload");

    private final LandsX pl;

    public LandCommand(LandsX pl) { this.pl = pl; }

    private Land need(Player p) {
        Land l = pl.actions().resolve(p);
        if (l == null) Msg.send(p, "&cHãy đứng trong land của bạn (hoặc chỉ sở hữu đúng 1 land).");
        return l;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("reload")) {
            if (!s.hasPermission("landsx.admin")) { Msg.send(s, "&cKhông đủ quyền."); return true; }
            pl.reloadConfig();
            Msg.send(s, "&aĐã reload config.");
            return true;
        }
        if (!(s instanceof Player p)) { Msg.send(s, "&cChỉ người chơi mới dùng được lệnh này."); return true; }
        LandActions act = pl.actions();
        if (a.length == 0) { Menus.main(pl, p); return true; }

        switch (a[0].toLowerCase()) {
            case "help": help(p); break;
            case "create":
                if (a.length < 2) Msg.send(p, "&cDùng: /land create <tên>"); else act.create(p, a[1]);
                break;
            case "claim": { Land l = need(p); if (l != null) act.claim(p, l); break; }
            case "unclaim": { Land l = need(p); if (l != null) act.unclaim(p, l); break; }
            case "delete": {
                Land l = need(p);
                if (l == null) break;
                if (a.length >= 2 && a[1].equalsIgnoreCase("confirm")) act.delete(p, l);
                else Msg.send(p, "&cXác nhận xóa land &f" + l.name() + "&c bằng: &f/land delete confirm");
                break;
            }
            case "trust": {
                Land l = need(p);
                if (l == null) break;
                if (a.length < 2) Msg.send(p, "&cDùng: /land trust <người chơi>"); else act.trust(p, l, a[1]);
                break;
            }
            case "untrust": {
                Land l = need(p);
                if (l == null) break;
                if (a.length < 2) { Msg.send(p, "&cDùng: /land untrust <người chơi>"); break; }
                OfflinePlayer t = Bukkit.getOfflinePlayer(a[1]);
                act.untrust(p, l, t.getUniqueId());
                break;
            }
            case "tp": {
                if (a.length < 2) { Menus.myLands(pl, p); break; }
                Land t = pl.lands().byName(a[1]);
                if (t == null) Msg.send(p, "&cKhông có land tên &f" + a[1] + "&c.");
                else act.teleport(p, t, a.length > 2 ? a[2] : null);
                break;
            }
            case "setspawn": { Land l = need(p); if (l != null) act.setSpawn(p, l); break; }
            case "warp": {
                if (a.length < 2) { Menus.pick(pl, p, false, l -> Menus.warps(pl, p, l)); break; }
                Land target = pl.lands().at(p.getLocation());
                if (target == null || !act.canAccess(p, target) || !target.warps().containsKey(a[1])) {
                    target = null;
                    for (Land l : pl.lands().accessible(p.getUniqueId())) if (l.warps().containsKey(a[1])) { target = l; break; }
                }
                if (target == null) Msg.send(p, "&cKhông tìm thấy warp &f" + a[1] + "&c.");
                else act.teleport(p, target, a[1]);
                break;
            }
            case "setwarp": {
                Land l = need(p);
                if (l == null) break;
                if (a.length < 2) Msg.send(p, "&cDùng: /land setwarp <tên>"); else act.addWarp(p, l, a[1]);
                break;
            }
            case "delwarp": {
                Land l = need(p);
                if (l == null) break;
                if (a.length < 2) Msg.send(p, "&cDùng: /land delwarp <tên>"); else act.delWarp(p, l, a[1]);
                break;
            }
            case "map": act.sendMap(p); break;
            case "settings": Menus.pick(pl, p, true, l -> Menus.settings(pl, p, l)); break;
            case "manage": Menus.pick(pl, p, true, l -> Menus.manage(pl, p, l)); break;
            case "rename": {
                Land l = need(p);
                if (l == null) break;
                if (a.length < 2) Msg.send(p, "&cDùng: /land rename <tên mới>"); else act.rename(p, l, a[1]);
                break;
            }
            case "info": {
                Land l = pl.lands().at(p.getLocation());
                if (l == null) { Msg.send(p, "&7Bạn đang ở vùng hoang dã."); break; }
                Msg.send(p, "&aLand &f" + l.name() + " &7| Chủ: &f" + Msg.name(l.owner())
                        + " &7| Chunk: &f" + l.chunks().size() + " &7| Thành viên: &f" + l.members().size()
                        + " &7| Warp: &f" + l.warps().size());
                break;
            }
            default: help(p);
        }
        return true;
    }

    private void help(Player p) {
        String[] lines = {
                "&a/land &7- Mở menu chính",
                "&a/land create <tên> &7- Tạo land ở chunk đang đứng",
                "&a/land claim | unclaim &7- Mua thêm / bỏ chunk đang đứng",
                "&a/land trust | untrust <tên> &7- Mời / thu hồi quyền",
                "&a/land manage | settings &7- Quản lý / cài đặt",
                "&a/land tp [land] [warp] &7- Teleport về land",
                "&a/land warp [tên] | setwarp | delwarp <tên> &7- Điểm warp",
                "&a/land setspawn &7- Đặt điểm teleport",
                "&a/land map | info &7- Bản đồ / thông tin",
                "&a/land rename <tên> &7- Đổi tên",
                "&a/land delete confirm &7- Xóa land"};
        p.sendMessage(Msg.c("&8&m      &r &6LandsX &8&m      "));
        for (String l : lines) p.sendMessage(Msg.c(l));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        if (!(s instanceof Player p)) return List.of();
        List<String> out = new ArrayList<>();
        if (a.length == 1) out.addAll(SUBS);
        else if (a.length == 2) {
            switch (a[0].toLowerCase()) {
                case "trust": Bukkit.getOnlinePlayers().forEach(o -> out.add(o.getName())); break;
                case "untrust": {
                    Land l = pl.actions().resolve(p);
                    if (l != null) l.members().keySet().forEach(u -> out.add(Msg.name(u)));
                    break;
                }
                case "tp": pl.lands().accessible(p.getUniqueId()).forEach(x -> out.add(x.name())); break;
                case "warp": case "delwarp": {
                    for (Land x : pl.lands().accessible(p.getUniqueId())) out.addAll(x.warps().keySet());
                    break;
                }
                default: break;
            }
        } else if (a.length == 3 && a[0].equalsIgnoreCase("tp")) {
            Land t = pl.lands().byName(a[1]);
            if (t != null) out.addAll(t.warps().keySet());
        }
        String last = a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
