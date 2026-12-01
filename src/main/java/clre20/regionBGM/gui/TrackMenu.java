package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Playlist;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Collections;

/** 播放清單裡的一首：試聽、移動順序、移除。 */
public final class TrackMenu extends Menu {

    private final PlaylistMenu back;
    private int index;

    public TrackMenu(RegionBGM plugin, PlaylistMenu back, int index) {
        super(plugin, 3, plugin.messages().get("gui.track.title"));
        this.back = back;
        this.index = index;
    }

    private Playlist playlist(Player p) {
        if (!back.alive(p)) {
            return null;
        }
        Playlist pl = back.playlist();
        if (index >= pl.tracks.size()) {
            back.open(p);
            return null;
        }
        return pl;
    }

    @Override
    protected void build() {
        Playlist pl = back.playlist();
        if (index >= pl.tracks.size()) {
            return;
        }
        String entry = pl.tracks.get(index);
        set(4, PlaylistMenu.trackIcon(plugin, entry, index + 1, "gui.track.none"), null);
        set(10, button(Material.JUKEBOX, "gui.track.preview"), p -> {
            if (playlist(p) != null && !plugin.music().preview(p, entry)) {
                plugin.messages().send(p, "track.cannot-play");
            }
        });
        set(11, button(Material.RED_DYE, "gui.track.stop"), p -> plugin.music().stopPreview(p));
        set(13, button(Material.SPECTRAL_ARROW, "gui.track.up"), p -> move(p, -1));
        set(14, button(Material.SPECTRAL_ARROW, "gui.track.down"), p -> move(p, 1));
        set(16, button(Material.LAVA_BUCKET, "gui.track.remove"), p -> {
            Playlist l = playlist(p);
            if (l != null) {
                l.tracks.remove(index);
                plugin.playlists().markDirty(l);
                back.open(p);
            }
        });
        set(22, button(Material.ARROW, "gui.common.back"), back::open);
    }

    private void move(Player p, int delta) {
        Playlist l = playlist(p);
        if (l == null) {
            return;
        }
        int to = index + delta;
        if (to < 0 || to >= l.tracks.size()) {
            return;
        }
        Collections.swap(l.tracks, index, to);
        index = to;
        plugin.playlists().markDirty(l);
        redraw();
    }
}
