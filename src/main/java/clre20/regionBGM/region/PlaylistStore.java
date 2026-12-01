package clre20.regionBGM.region;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Playlist;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

/** playlists/ 資料夾：每個播放清單一個 .yml。 */
public final class PlaylistStore extends FolderStore<Playlist> {

    public static final int MAX_TRACKS = 200;

    public PlaylistStore(RegionBGM plugin) {
        super(plugin, "playlists");
    }

    @Override
    protected String nameOf(Playlist item) {
        return item.name;
    }

    @Override
    protected Playlist parse(String name, YamlConfiguration y) {
        Playlist p = new Playlist(name);
        p.mode = Playlist.Mode.parse(y.getString("mode", "order"));
        for (String t : y.getStringList("tracks")) {
            if (p.tracks.size() >= MAX_TRACKS) {
                break;
            }
            if (t != null && !t.isBlank()) {
                p.tracks.add(t.trim());
            }
        }
        return p;
    }

    @Override
    protected void write(Playlist p, YamlConfiguration y) {
        y.options().setHeader(List.of(
                "RegionBGM 播放清單。建議用 /bgm 的箱子介面編輯，手動修改後請執行 /bgm reload。",
                "mode：order（依序輪播）、shuffle（每輪打亂順序）、random（每首隨機挑）。",
                "tracks：custom:<sounds 資料夾裡的路徑，不含 .ogg> 或原版音效，例如 minecraft:music_disc.cat；",
                "長度不固定的原版音效要在後面加 |秒數，例如 minecraft:music.overworld.cherry_grove|180。"));
        y.set("mode", p.mode.id());
        y.set("tracks", new ArrayList<>(p.tracks));
    }
}
