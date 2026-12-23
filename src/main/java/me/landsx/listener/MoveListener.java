package me.landsx.listener;

import me.landsx.LandsX;
import me.landsx.model.Land;
import me.landsx.util.Msg;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class MoveListener implements Listener {
    private final LandsX pl;

    public MoveListener(LandsX pl) { this.pl = pl; }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Location f = e.getFrom(), t = e.getTo();
        if (t == null) return;
        if (f.getWorld() == t.getWorld() && (f.getBlockX() >> 4) == (t.getBlockX() >> 4) && (f.getBlockZ() >> 4) == (t.getBlockZ() >> 4)) return;
        Land a = pl.lands().at(f), b = pl.lands().at(t);
        if (a == b) return;
        Player p = e.getPlayer();
        if (b != null) Msg.bar(p, "&aBạn đã vào land &f" + b.name() + " &7(chủ: " + Msg.name(b.owner()) + ")");
        else Msg.bar(p, "&7Bạn đã rời land &f" + a.name());
    }
}
