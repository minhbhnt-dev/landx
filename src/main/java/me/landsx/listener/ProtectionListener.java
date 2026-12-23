package me.landsx.listener;

import me.landsx.LandsX;
import me.landsx.model.Land;
import me.landsx.model.LandFlag;
import me.landsx.model.MemberPerm;
import me.landsx.util.Msg;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.*;

public class ProtectionListener implements Listener {
    private final LandsX pl;

    public ProtectionListener(LandsX pl) { this.pl = pl; }

    private Land at(Location l) { return pl.lands().at(l); }
    private Land at(Block b) { return pl.lands().at(b.getLocation()); }

    /** true = bị chặn (đã báo cho người chơi). */
    private boolean denied(Player p, Location loc, MemberPerm perm) {
        Land l = at(loc);
        if (l == null || p.hasPermission("landsx.bypass")) return false;
        if (l.hasPerm(p.getUniqueId(), perm)) return false;
        if (perm == MemberPerm.INTERACT && l.flag(LandFlag.VISITOR_INTERACT)) return false;
        Msg.bar(p, "&cBạn không có quyền ở land &f" + l.name());
        return true;
    }

    // ---------- Người chơi: phá / đặt / tương tác ----------
    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (denied(e.getPlayer(), e.getBlock().getLocation(), MemberPerm.BREAK)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (denied(e.getPlayer(), e.getBlock().getLocation(), MemberPerm.BUILD)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (denied(e.getPlayer(), e.getBlock().getLocation(), MemberPerm.BUILD)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (denied(e.getPlayer(), e.getBlock().getLocation(), MemberPerm.BREAK)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (b == null) return;
        Player p = e.getPlayer();
        if (e.getAction() == Action.PHYSICAL) {
            if (denied(p, b.getLocation(), MemberPerm.INTERACT)) e.setCancelled(true);
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        MemberPerm need = null;
        if (b.getState() instanceof Container) need = MemberPerm.CONTAINER;
        else if (b.getType().isInteractable()) need = MemberPerm.INTERACT;
        if (need != null && denied(p, b.getLocation(), need)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (e.getRightClicked() instanceof Player) return;
        if (denied(e.getPlayer(), e.getRightClicked().getLocation(), MemberPerm.INTERACT)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        if (denied(e.getPlayer(), e.getRightClicked().getLocation(), MemberPerm.INTERACT)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent e) {
        Player p = attacker(e.getRemover());
        if (p != null && denied(p, e.getEntity().getLocation(), MemberPerm.BREAK)) e.setCancelled(true);
    }

    // ---------- PvP / đánh động vật ----------
    private Player attacker(Entity d) {
        if (d instanceof Player direct) return direct;
        if (d instanceof Projectile proj && proj.getShooter() instanceof Player shooter) return shooter;
        return null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        Player atk = attacker(e.getDamager());
        if (atk == null) return;
        Entity v = e.getEntity();
        if (v instanceof Player) {
            Land lv = at(v.getLocation()), la = at(atk.getLocation());
            if ((lv != null && !lv.flag(LandFlag.PVP)) || (la != null && !la.flag(LandFlag.PVP))) {
                e.setCancelled(true);
                Msg.bar(atk, "&cPvP đang tắt ở đây");
            }
            return;
        }
        if (v instanceof Enemy) return;
        if (denied(atk, v.getLocation(), MemberPerm.BREAK)) e.setCancelled(true);
    }

    // ---------- Nổ / mob / lửa ----------
    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> {
            Land l = at(b);
            return l != null && !l.flag(LandFlag.EXPLOSION);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> {
            Land l = at(b);
            return l != null && !l.flag(LandFlag.EXPLOSION);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobGrief(EntityChangeBlockEvent e) {
        if (!(e.getEntity() instanceof Mob)) return;
        Land l = at(e.getBlock());
        if (l != null && !l.flag(LandFlag.MOB_GRIEF)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        CreatureSpawnEvent.SpawnReason r = e.getSpawnReason();
        if (r != CreatureSpawnEvent.SpawnReason.NATURAL && r != CreatureSpawnEvent.SpawnReason.REINFORCEMENTS) return;
        Land l = at(e.getLocation());
        if (l == null) return;
        Entity en = e.getEntity();
        if (en instanceof Enemy) {
            if (!l.flag(LandFlag.MONSTER_SPAWN)) e.setCancelled(true);
        } else if (en instanceof Animals || en instanceof WaterMob || en instanceof Ambient) {
            if (!l.flag(LandFlag.ANIMAL_SPAWN)) e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBurn(BlockBurnEvent e) {
        Land l = at(e.getBlock());
        if (l != null && !l.flag(LandFlag.FIRE_SPREAD)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent e) {
        BlockIgniteEvent.IgniteCause c = e.getCause();
        if (c != BlockIgniteEvent.IgniteCause.SPREAD && c != BlockIgniteEvent.IgniteCause.LAVA && c != BlockIgniteEvent.IgniteCause.LIGHTNING) return;
        Land l = at(e.getBlock());
        if (l != null && !l.flag(LandFlag.FIRE_SPREAD)) e.setCancelled(true);
    }

    // ---------- Nước/lava và piston từ ngoài tràn vào land ----------
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent e) {
        Land to = at(e.getToBlock());
        if (to != null && to != at(e.getBlock())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        Land src = at(e.getBlock());
        Land head = at(e.getBlock().getRelative(e.getDirection()));
        if (head != null && head != src) { e.setCancelled(true); return; }
        for (Block b : e.getBlocks()) {
            Land d = at(b.getRelative(e.getDirection()));
            if (d != null && d != src) { e.setCancelled(true); return; }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent e) {
        Land src = at(e.getBlock());
        for (Block b : e.getBlocks()) {
            Land d = at(b);
            if (d != null && d != src) { e.setCancelled(true); return; }
        }
    }
}
