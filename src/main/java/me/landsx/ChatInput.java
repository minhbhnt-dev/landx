package me.landsx;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.landsx.util.Msg;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Cho GUI hỏi người chơi nhập chữ qua chat (tên land, tên người chơi, tên warp...). */
public class ChatInput implements Listener {
    private final LandsX plugin;
    private final Map<UUID, Consumer<String>> pending = new ConcurrentHashMap<>();

    public ChatInput(LandsX plugin) { this.plugin = plugin; }

    public void ask(Player p, String prompt, Consumer<String> callback) {
        Bukkit.getScheduler().runTask(plugin, () -> p.closeInventory());
        Msg.send(p, prompt + " &8(gõ &ccancel&8 để hủy)");
        pending.put(p.getUniqueId(), callback);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Consumer<String> cb = pending.remove(e.getPlayer().getUniqueId());
        if (cb == null) return;
        e.setCancelled(true);
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (msg.equalsIgnoreCase("cancel")) Msg.send(p, "Đã hủy.");
            else cb.accept(msg);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { pending.remove(e.getPlayer().getUniqueId()); }
}
