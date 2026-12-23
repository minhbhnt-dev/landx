package me.landsx.gui;

import me.landsx.LandActions;
import me.landsx.LandsX;
import me.landsx.model.*;
import me.landsx.util.Items;
import me.landsx.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.function.Consumer;

public final class Menus {
    private Menus() {}

    private static void fill(Gui g, int rows) {
        ItemStack f = Items.of(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < rows * 9; i++) g.set(i, f);
    }

    private static String onOff(boolean on) { return on ? "&aBẬT" : "&cTẮT"; }

    // ================= MENU CHÍNH (/land) =================
    public static void main(LandsX pl, Player p) {
        new Gui("&8Lands › Menu chính", 3, g -> {
            fill(g, 3);
            LandActions a = pl.actions();
            double createPrice = pl.getConfig().getDouble("economy.create-price", 0);
            Land first = pl.lands().ownedBy(p.getUniqueId()).stream().findFirst().orElse(null);

            g.set(10, Items.of(Material.GRASS_BLOCK, "&aMy Lands", "&7Land bạn sở hữu và được trust", "", "&eClick để mở"),
                    e -> myLands(pl, p));
            g.set(11, Items.of(Material.EMERALD, "&aCreate Land", "&7Tạo land tại chunk bạn đang đứng",
                    "&7Giá: &f" + pl.economy().fmt(createPrice), "", "&eClick để nhập tên"),
                    e -> pl.chatInput().ask(p, "Nhập &ftên land&7:", n -> a.create(p, n)));
            g.set(12, Items.of(Material.WRITABLE_BOOK, "&bLand Management", "&7Thành viên và quyền hạn"),
                    e -> pick(pl, p, true, l -> manage(pl, p, l)));
            g.set(13, Items.of(Material.COMPARATOR, "&dLand Settings", "&7PvP, mob, explosion..."),
                    e -> pick(pl, p, true, l -> settings(pl, p, l)));
            g.set(14, Items.of(Material.ENDER_PEARL, "&5Land Warp", "&7Các điểm warp của land"),
                    e -> pick(pl, p, false, l -> warps(pl, p, l)));
            g.set(15, Items.of(Material.FILLED_MAP, "&6Land Map", "&7Bản đồ chunk xung quanh"),
                    e -> { p.closeInventory(); a.sendMap(p); });
            g.set(16, Items.of(Material.GOLD_NUGGET, "&6Claim chunk", "&7Mua thêm chunk bạn đang đứng"),
                    e -> pick(pl, p, true, l -> { a.claim(p, l); p.closeInventory(); }));
            g.set(22, Items.of(Material.GOLD_INGOT, "&6Kinh tế",
                    "&7Số dư: &f" + pl.economy().fmt(pl.economy().balance(p)),
                    "&7Chunk tiếp theo: &f" + pl.economy().fmt(a.nextChunkPrice(first == null ? 0 : first.chunks().size())),
                    "&7Tổng chunk sở hữu: &f" + pl.lands().totalChunks(p.getUniqueId())));
        }).open(p);
    }

    // ================= Chọn land =================
    /** Nếu đang đứng trong land phù hợp / chỉ có 1 land thì dùng luôn, ngược lại mở danh sách để chọn. */
    public static void pick(LandsX pl, Player p, boolean ownedOnly, Consumer<Land> then) {
        LandActions a = pl.actions();
        Land here = pl.lands().at(p.getLocation());
        if (here != null && (ownedOnly ? a.canManage(p, here) : a.canAccess(p, here))) { then.accept(here); return; }
        List<Land> list = ownedOnly ? pl.lands().ownedBy(p.getUniqueId()) : pl.lands().accessible(p.getUniqueId());
        if (list.isEmpty()) { p.closeInventory(); Msg.send(p, "&cBạn chưa có land phù hợp. Hãy tạo land trước."); return; }
        if (list.size() == 1) { then.accept(list.get(0)); return; }
        list(pl, p, "&8Chọn land", list, then, then);
    }

    public static void list(LandsX pl, Player p, String title, List<Land> lands, Consumer<Land> left, Consumer<Land> right) {
        new Gui(title, 6, g -> {
            int slot = 0;
            for (Land l : lands) {
                if (slot >= 45) break;
                boolean own = l.isOwner(p.getUniqueId());
                List<String> lore = new ArrayList<>(List.of(
                        "&7Chủ: &f" + Msg.name(l.owner()),
                        "&7Chunk: &f" + l.chunks().size(),
                        "&7Thành viên: &f" + l.members().size(), ""));
                if (left == right) lore.add("&eClick: &7Chọn");
                else { lore.add("&eChuột trái: &7Teleport"); lore.add("&eChuột phải: &7Quản lý"); }
                g.set(slot++, Items.of(own ? Material.GRASS_BLOCK : Material.OAK_SIGN, "&a" + l.name(), lore),
                        e -> { if (e.isRightClick()) right.accept(l); else left.accept(l); });
            }
            g.set(49, Items.of(Material.ARROW, "&7« Quay lại"), e -> main(pl, p));
        }).open(p);
    }

    // ================= My Lands =================
    public static void myLands(LandsX pl, Player p) {
        List<Land> all = pl.lands().accessible(p.getUniqueId());
        if (all.isEmpty()) { p.closeInventory(); Msg.send(p, "&cBạn chưa có land nào."); return; }
        list(pl, p, "&8My Lands", all,
                l -> { p.closeInventory(); pl.actions().teleport(p, l, null); },
                l -> { if (pl.actions().canManage(p, l)) manage(pl, p, l); else Msg.send(p, "&cBạn không phải chủ land này."); });
    }

    // ================= Land Management =================
    public static void manage(LandsX pl, Player p, Land l) {
        new Gui("&8Land › " + l.name(), 3, g -> {
            fill(g, 3);
            LandActions a = pl.actions();
            g.set(10, Items.of(Material.PLAYER_HEAD, "&bThành viên", "&7Trust / Untrust và chỉnh quyền",
                    "&7Hiện có: &f" + l.members().size()), e -> members(pl, p, l));
            g.set(11, Items.of(Material.COMPARATOR, "&dCài đặt land", "&7PvP, mob, explosion..."), e -> settings(pl, p, l));
            g.set(12, Items.of(Material.ENDER_PEARL, "&5Warps", "&7" + l.warps().size() + " warp"), e -> warps(pl, p, l));
            g.set(13, Items.of(Material.GOLD_NUGGET, "&6Claim chunk này",
                    "&7Giá: &f" + pl.economy().fmt(a.nextChunkPrice(l.chunks().size())),
                    "&7Chunk: &f" + l.chunks().size() + "/" + pl.getConfig().getInt("max-chunks-per-land", 50)),
                    e -> { a.claim(p, l); p.closeInventory(); });
            g.set(14, Items.of(Material.BARRIER, "&cUnclaim chunk này", "&7Hoàn lại một phần tiền"),
                    e -> { a.unclaim(p, l); p.closeInventory(); });
            g.set(15, Items.of(Material.RED_BED, "&aĐặt điểm teleport", "&7Tại vị trí hiện tại"),
                    e -> { a.setSpawn(p, l); p.closeInventory(); });
            g.set(16, Items.of(Material.NAME_TAG, "&eĐổi tên land"),
                    e -> pl.chatInput().ask(p, "Nhập &ftên mới&7:", n -> a.rename(p, l, n)));
            g.set(22, Items.of(Material.TNT, "&4Xóa land", "&7Shift + chuột phải để xác nhận"), e -> {
                if (e.isShiftClick() && e.isRightClick()) { a.delete(p, l); p.closeInventory(); }
            });
            g.set(18, Items.of(Material.ARROW, "&7« Quay lại"), e -> main(pl, p));
        }).open(p);
    }

    // ================= Thành viên =================
    public static void members(LandsX pl, Player p, Land l) {
        new Gui("&8Thành viên › " + l.name(), 6, g -> {
            int slot = 0;
            for (Map.Entry<UUID, EnumSet<MemberPerm>> en : l.members().entrySet()) {
                if (slot >= 45) break;
                UUID u = en.getKey();
                OfflinePlayer op = Bukkit.getOfflinePlayer(u);
                g.set(slot++, Items.head(op, "&f" + Msg.name(u),
                        "&7Quyền: &f" + en.getValue().size() + "/" + MemberPerm.values().length, "",
                        "&eClick: &7chỉnh quyền", "&cShift + chuột phải: &7Untrust"), e -> {
                    if (e.isShiftClick() && e.isRightClick()) { pl.actions().untrust(p, l, u); members(pl, p, l); }
                    else perms(pl, p, l, u);
                });
            }
            g.set(49, Items.of(Material.EMERALD, "&aTrust người chơi", "&7Mời người khác vào land"),
                    e -> pl.chatInput().ask(p, "Nhập &ftên người chơi&7:", n -> { pl.actions().trust(p, l, n); members(pl, p, l); }));
            g.set(45, Items.of(Material.ARROW, "&7« Quay lại"), e -> manage(pl, p, l));
        }).open(p);
    }

    public static void perms(LandsX pl, Player p, Land l, UUID u) {
        new Gui("&8Quyền › " + Msg.name(u), 3, g -> {
            fill(g, 3);
            EnumSet<MemberPerm> cur = l.members().get(u);
            final EnumSet<MemberPerm> set = cur == null ? EnumSet.noneOf(MemberPerm.class) : cur;
            int slot = 10;
            for (MemberPerm mp : MemberPerm.values()) {
                boolean on = set.contains(mp);
                g.set(slot++, Items.of(mp.icon(), (on ? "&a" : "&c") + mp.display(), "&7" + mp.desc(), "",
                        "&7Trạng thái: " + onOff(on), "&eClick để đổi"), e -> {
                    if (on) set.remove(mp); else set.add(mp);
                    pl.lands().markDirty();
                    g.render();
                });
            }
            g.set(22, Items.of(Material.ARROW, "&7« Quay lại"), e -> members(pl, p, l));
        }).open(p);
    }

    // ================= Land Settings =================
    public static void settings(LandsX pl, Player p, Land l) {
        new Gui("&8Cài đặt › " + l.name(), 3, g -> {
            fill(g, 3);
            int slot = 10;
            for (LandFlag f : LandFlag.values()) {
                boolean on = l.flag(f);
                g.set(slot++, Items.of(f.icon(), (on ? "&a" : "&c") + f.display(), "&7" + f.desc(), "",
                        "&7Trạng thái: " + onOff(on), "&eClick để đổi"), e -> {
                    if (!pl.actions().canManage(p, l)) { Msg.send(p, "&cChỉ chủ land mới đổi được."); return; }
                    l.flags().put(f, !on);
                    pl.lands().markDirty();
                    g.render();
                });
            }
            g.set(22, Items.of(Material.ARROW, "&7« Quay lại"),
                    e -> { if (pl.actions().canManage(p, l)) manage(pl, p, l); else main(pl, p); });
        }).open(p);
    }

    // ================= Land Warp =================
    public static void warps(LandsX pl, Player p, Land l) {
        new Gui("&8Warp › " + l.name(), 6, g -> {
            LandActions a = pl.actions();
            boolean mgr = a.canManage(p, l);
            int slot = 0;
            for (String w : new ArrayList<>(l.warps().keySet())) {
                if (slot >= 45) break;
                g.set(slot++, Items.of(Material.ENDER_PEARL, "&d" + w, "&eClick: &7Teleport",
                        mgr ? "&cShift + chuột phải: &7Xóa warp" : ""), e -> {
                    if (mgr && e.isShiftClick() && e.isRightClick()) { a.delWarp(p, l, w); warps(pl, p, l); }
                    else { p.closeInventory(); a.teleport(p, l, w); }
                });
            }
            if (mgr) g.set(49, Items.of(Material.EMERALD, "&aTạo warp mới",
                    "&7Tại vị trí hiện tại", "&7Đã dùng: &f" + l.warps().size() + "/" + pl.getConfig().getInt("max-warps-per-land", 5)),
                    e -> pl.chatInput().ask(p, "Nhập &ftên warp&7 (A-Z, 0-9, _ -):", n -> { a.addWarp(p, l, n); warps(pl, p, l); }));
            g.set(45, Items.of(Material.ARROW, "&7« Quay lại"), e -> { if (mgr) manage(pl, p, l); else main(pl, p); });
        }).open(p);
    }
}
