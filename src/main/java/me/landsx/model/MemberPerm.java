package me.landsx.model;

import org.bukkit.Material;

public enum MemberPerm {
    BUILD("Đặt block", "Cho phép đặt block", Material.BRICKS),
    BREAK("Phá block", "Cho phép phá block, đánh động vật", Material.IRON_PICKAXE),
    INTERACT("Tương tác", "Cửa, nút, cần gạt, bàn chế tạo...", Material.OAK_DOOR),
    CONTAINER("Mở rương", "Rương, lò nung, thùng...", Material.CHEST);

    private final String display, desc;
    private final Material icon;

    MemberPerm(String display, String desc, Material icon) {
        this.display = display;
        this.desc = desc;
        this.icon = icon;
    }

    public String display() { return display; }
    public String desc() { return desc; }
    public Material icon() { return icon; }
}
