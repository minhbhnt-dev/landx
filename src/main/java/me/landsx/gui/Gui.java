package me.landsx.gui;

import me.landsx.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class Gui implements InventoryHolder {
    private final Inventory inv;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    private final Consumer<Gui> builder;

    public Gui(String title, int rows, Consumer<Gui> builder) {
        this.builder = builder;
        this.inv = Bukkit.createInventory(this, rows * 9, Msg.c(title));
    }

    public void open(Player p) {
        render();
        p.openInventory(inv);
    }

    /** Vẽ lại nội dung (dùng sau khi bật/tắt một nút). */
    public void render() {
        inv.clear();
        actions.clear();
        builder.accept(this);
    }

    public void set(int slot, ItemStack it) {
        inv.setItem(slot, it);
        actions.remove(slot);
    }

    public void set(int slot, ItemStack it, Consumer<InventoryClickEvent> action) {
        inv.setItem(slot, it);
        actions.put(slot, action);
    }

    public void handle(InventoryClickEvent e) {
        Consumer<InventoryClickEvent> a = actions.get(e.getRawSlot());
        if (a != null) a.accept(e);
    }

    @Override
    public Inventory getInventory() { return inv; }
}
