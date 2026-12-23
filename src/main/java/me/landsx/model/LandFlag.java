package me.landsx.model;

import org.bukkit.Material;

public enum LandFlag {
    PVP("PvP", "Người chơi đánh nhau được", Material.IRON_SWORD, false),
    MONSTER_SPAWN("Quái vật spawn", "Quái hostile tự spawn", Material.ZOMBIE_HEAD, false),
    ANIMAL_SPAWN("Động vật spawn", "Động vật tự spawn", Material.WHEAT, true),
    EXPLOSION("Nổ", "Creeper/TNT phá block", Material.TNT, false),
    FIRE_SPREAD("Cháy lan", "Lửa lan và đốt block", Material.FLINT_AND_STEEL, false),
    MOB_GRIEF("Mob phá block", "Enderman, Ravager... đổi block", Material.CREEPER_HEAD, false),
    VISITOR_INTERACT("Khách tương tác", "Khách dùng cửa, nút, cần gạt", Material.OAK_DOOR, false);

    private final String display, desc;
    private final Material icon;
    private final boolean def;

    LandFlag(String display, String desc, Material icon, boolean def) {
        this.display = display;
        this.desc = desc;
        this.icon = icon;
        this.def = def;
    }

    public String display() { return display; }
    public String desc() { return desc; }
    public Material icon() { return icon; }
    public boolean def() { return def; }
}
