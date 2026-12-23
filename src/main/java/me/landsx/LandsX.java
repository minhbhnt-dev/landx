package me.landsx;

import me.landsx.command.LandCommand;
import me.landsx.gui.GuiListener;
import me.landsx.listener.MoveListener;
import me.landsx.listener.ProtectionListener;
import me.landsx.model.LandManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LandsX extends JavaPlugin {
    private LandManager lands;
    private EconomyHook economy;
    private LandActions actions;
    private ChatInput chatInput;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lands = new LandManager(this);
        lands.load();
        economy = new EconomyHook(this);
        actions = new LandActions(this);
        chatInput = new ChatInput(this);

        var pm = getServer().getPluginManager();
        pm.registerEvents(new ProtectionListener(this), this);
        pm.registerEvents(new MoveListener(this), this);
        pm.registerEvents(new GuiListener(), this);
        pm.registerEvents(chatInput, this);

        LandCommand cmd = new LandCommand(this);
        getCommand("land").setExecutor(cmd);
        getCommand("land").setTabCompleter(cmd);

        if (pm.getPlugin("PlaceholderAPI") != null) {
            new LandsExpansion(this).register();
            getLogger().info("Đã đăng ký PlaceholderAPI (%lands_*%).");
        }
        if (pm.getPlugin("Vault") == null) getLogger().warning("Không có Vault: các chức năng tốn tiền sẽ bị chặn.");

        // tự lưu mỗi 30 giây nếu có thay đổi
        getServer().getScheduler().runTaskTimer(this, lands::saveIfDirty, 600L, 600L);
    }

    @Override
    public void onDisable() {
        if (lands != null) lands.save();
    }

    public LandManager lands() { return lands; }
    public EconomyHook economy() { return economy; }
    public LandActions actions() { return actions; }
    public ChatInput chatInput() { return chatInput; }
}
