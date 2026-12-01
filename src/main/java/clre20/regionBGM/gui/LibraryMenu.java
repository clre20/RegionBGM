package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Playlist;
import clre20.regionBGM.music.MusicService;
import clre20.regionBGM.music.TrackLibrary;
import clre20.regionBGM.region.PlaylistStore;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 音樂庫：sounds/ 裡的自訂音樂與原版唱片。
 * 從播放清單打開時，點一下把曲目加到清單最後；從主選單打開時，點一下試聽。
 */
public final class LibraryMenu extends Menu {

    private static final int PER_PAGE = 45;
    /** 加入目標；null = 只是瀏覽。 */
    private final PlaylistMenu target;
    private final Menu back;
    private int page;

    public LibraryMenu(RegionBGM plugin, PlaylistMenu target, Menu back) {
        super(plugin, 6, plugin.messages().get(target == null ? "gui.library.title" : "gui.library.title-add"));
        this.target = target;
        this.back = back;
    }

    private record Entry(String ref, ItemStack icon) {
    }

    private List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        String clickKey = target == null ? "gui.library.click-preview" : "gui.library.click-add";
        for (TrackLibrary.CustomFile f : plugin.library().customFiles()) {
            if (f.valid()) {
                out.add(new Entry(f.ref(), PlaylistMenu.trackIcon(plugin, f.ref(), out.size() + 1, clickKey)));
            } else {
                out.add(new Entry(null, icon(Material.BARRIER, text("gui.library.bad-file", "file", f.path()),
                        lines("gui.library.bad-file-lore", "reason", text(f.error())))));
            }
        }
        for (String disc : plugin.library().discs()) {
            out.add(new Entry(disc, PlaylistMenu.trackIcon(plugin, disc, out.size() + 1, clickKey)));
        }
        return out;
    }

    @Override
    protected void build() {
        List<Entry> list = entries();
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= list.size()) {
                break;
            }
            Entry e = list.get(idx);
            set(i, e.icon(), e.ref() == null ? null : p -> pick(p, e.ref()));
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
        set(48, button(Material.RED_DYE, "gui.track.stop"), p -> plugin.music().stopPreview(p));
        if (target != null) {
            set(50, button(Material.NAME_TAG, "gui.library.other"), p -> ask(p, "input.vanilla-sound", input -> {
                // 「minecraft:music.xxx 180」或「minecraft:music.xxx|180」
                String t = input.trim().replaceAll("\\s+", "|");
                if (plugin.library().resolve(t) == null || t.startsWith(TrackLibrary.CUSTOM)) {
                    plugin.messages().send(p, "input.bad-sound");
                    return;
                }
                add(p, t);
            }, this));
        } else {
            set(50, button(Material.KNOWLEDGE_BOOK, "gui.library.help", "folder", "plugins/RegionBGM/sounds"), null);
        }
    }

    private void pick(Player p, String ref) {
        if (target == null) {
            if (!plugin.music().preview(p, ref)) {
                plugin.messages().send(p, "track.cannot-play");
            }
            return;
        }
        add(p, ref);
    }

    private void add(Player p, String entry) {
        if (!target.alive(p)) {
            return;
        }
        Playlist pl = target.playlist();
        if (pl.tracks.size() >= PlaylistStore.MAX_TRACKS) {
            plugin.messages().send(p, "playlist.too-many-tracks", "max", PlaylistStore.MAX_TRACKS);
            return;
        }
        pl.tracks.add(entry);
        plugin.playlists().markDirty(pl);
        plugin.messages().send(p, "playlist.track-added", "track", TrackLibrary.display(MusicService.refOf(entry)), "name", pl.name);
    }
}
