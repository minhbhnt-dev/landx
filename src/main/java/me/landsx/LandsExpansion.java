package me.landsx;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.landsx.model.Land;
import me.landsx.util.Msg;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Placeholder:
 *  %lands_count%, %lands_chunks_total%, %lands_trusted_count%, %lands_next_chunk_price%
 *  %lands_in_land%, %lands_current_name%, %lands_current_owner%, %lands_current_chunks%,
 *  %lands_current_members%, %lands_current_role%
 */
public class LandsExpansion extends PlaceholderExpansion {
    private final LandsX pl;

    public LandsExpansion(LandsX pl) { this.pl = pl; }

    @Override public String getIdentifier() { return "lands"; }
    @Override public String getAuthor() { return "LandsX"; }
    @Override public String getVersion() { return pl.getPluginMeta().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer off, String params) {
        if (off == null) return "";
        var u = off.getUniqueId();
        switch (params.toLowerCase()) {
            case "count": return String.valueOf(pl.lands().ownedBy(u).size());
            case "chunks_total": return String.valueOf(pl.lands().totalChunks(u));
            case "trusted_count": return String.valueOf(pl.lands().memberOf(u).size());
            case "next_chunk_price": {
                Land l = pl.lands().ownedBy(u).stream().findFirst().orElse(null);
                return String.valueOf((long) pl.actions().nextChunkPrice(l == null ? 0 : l.chunks().size()));
            }
        }
        Player p = off.getPlayer();
        if (p == null) return "";
        Land l = pl.lands().at(p.getLocation());
        switch (params.toLowerCase()) {
            case "in_land": return String.valueOf(l != null);
            case "current_name": return l == null ? "Hoang dã" : l.name();
            case "current_owner": return l == null ? "-" : Msg.name(l.owner());
            case "current_chunks": return l == null ? "0" : String.valueOf(l.chunks().size());
            case "current_members": return l == null ? "0" : String.valueOf(l.members().size());
            case "current_role":
                if (l == null) return "-";
                return l.isOwner(u) ? "Chủ sở hữu" : l.isMember(u) ? "Thành viên" : "Khách";
        }
        return null;
    }
}
