package clre20.regionBGM.command;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Playlist;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import clre20.regionBGM.util.Names;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 指令與箱子介面共用的新增、刪除動作（主執行緒）。 */
public final class RegionActions {

    public static final int MAX_REGIONS = 1000;
    public static final int MAX_PLAYLISTS = 1000;

    private RegionActions() {
    }

    /**
     * 新增區域：有指定世界時是整個世界；玩家選好兩個角落時是那個範圍；都沒有時是玩家所在的整個世界。
     *
     * @return 新的區域，失敗時回傳 null（已經告訴 sender 原因）
     */
    public static Region createRegion(RegionBGM plugin, CommandSender sender, String name, String worldName) {
        if (!Names.valid(name)) {
            plugin.messages().send(sender, "name-invalid");
            return null;
        }
        if (plugin.regions().get(name) != null) {
            plugin.messages().send(sender, "region.exists", "name", name);
            return null;
        }
        if (plugin.regions().all().size() >= MAX_REGIONS) {
            plugin.messages().send(sender, "region.too-many", "max", MAX_REGIONS);
            return null;
        }
        Region r = new Region(name);
        if (worldName != null) {
            World w = Bukkit.getWorld(worldName);
            if (w == null) {
                plugin.messages().send(sender, "region.no-world", "world", worldName);
                return null;
            }
            r.world = w.getName();
            r.wholeWorld = true;
        } else if (sender instanceof Player p) {
            Selections.Corner[] sel = plugin.selections().complete(p.getUniqueId());
            if (sel != null) {
                r.world = sel[0].world();
                r.setCorners(sel[0].x(), sel[0].y(), sel[0].z(), sel[1].x(), sel[1].y(), sel[1].z());
                r.priority = 10;
            } else {
                r.world = p.getWorld().getName();
                r.wholeWorld = true;
            }
        } else {
            plugin.messages().send(sender, "region.need-world");
            return null;
        }
        // 先放一條沒有條件的空規則，之後選播放清單就能用
        r.rules.add(new Rule());
        if (!plugin.regions().put(r)) {
            plugin.messages().send(sender, "name-invalid");
            return null;
        }
        plugin.regionsChanged();
        if (r.wholeWorld) {
            plugin.messages().send(sender, "region.created-world", "name", name, "world", r.world);
        } else {
            plugin.messages().send(sender, "region.created", "name", name, "world", r.world,
                    "from", r.minX + ", " + r.minY + ", " + r.minZ, "to", r.maxX + ", " + r.maxY + ", " + r.maxZ);
        }
        return r;
    }

    public static boolean deleteRegion(RegionBGM plugin, CommandSender sender, String name) {
        Region r = plugin.regions().get(name);
        if (r == null || !plugin.regions().remove(r.name)) {
            plugin.messages().send(sender, "region.not-found", "name", name);
            return false;
        }
        plugin.regionsChanged();
        plugin.messages().send(sender, "region.deleted", "name", r.name);
        return true;
    }

    public static Playlist createPlaylist(RegionBGM plugin, CommandSender sender, String name) {
        if (!Names.valid(name)) {
            plugin.messages().send(sender, "name-invalid");
            return null;
        }
        if (plugin.playlists().get(name) != null) {
            plugin.messages().send(sender, "playlist.exists", "name", name);
            return null;
        }
        if (plugin.playlists().all().size() >= MAX_PLAYLISTS) {
            plugin.messages().send(sender, "playlist.too-many", "max", MAX_PLAYLISTS);
            return null;
        }
        Playlist p = new Playlist(name);
        if (!plugin.playlists().put(p)) {
            plugin.messages().send(sender, "name-invalid");
            return null;
        }
        plugin.messages().send(sender, "playlist.created", "name", name);
        return p;
    }

    public static boolean deletePlaylist(RegionBGM plugin, CommandSender sender, String name) {
        Playlist p = plugin.playlists().get(name);
        if (p == null || !plugin.playlists().remove(p.name)) {
            plugin.messages().send(sender, "playlist.not-found", "name", name);
            return false;
        }
        plugin.messages().send(sender, "playlist.deleted", "name", p.name);
        return true;
    }
}
