package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.command.RegionActions;
import clre20.regionBGM.model.Playlist;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** 播放清單列表。 */
public final class PlaylistListMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final Menu back;
    private int page;

    public PlaylistListMenu(RegionBGM plugin, Menu back) {
        super(plugin, 6, plugin.messages().get("gui.playlists.title"));
        this.back = back;
    }

    @Override
    protected void build() {
        List<Playlist> list = new ArrayList<>(plugin.playlists().all());
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= list.size()) {
                break;
            }
            Playlist pl = list.get(idx);
            set(i, icon(Material.BOOK, text("gui.playlists.name", "name", pl.name),
                    lines("gui.playlists.lore", "count", pl.tracks.size(), "mode", text("mode." + pl.mode.id()))),
                    p -> new PlaylistMenu(plugin, pl, this).open(p));
        }
        if (page > 0) {
            set(46, button(Material.ARROW, "gui.common.prev"), p -> {
                page--;
                redraw();
            });
        }
        if (page < pages - 1) {
            set(52, button(Material.ARROW, "gui.common.next"), p -> {
                page++;
                redraw();
            });
        }
        set(45, button(Material.ARROW, "gui.common.back"), back::open);
        set(49, button(Material.EMERALD, "gui.playlists.create"), p -> ask(p, "input.playlist-name",
                input -> RegionActions.createPlaylist(plugin, p, input.trim()), this));
    }
}
