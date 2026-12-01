package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.command.RegionActions;
import clre20.regionBGM.model.Playlist;
import clre20.regionBGM.music.Track;
import clre20.regionBGM.music.TrackLibrary;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** 編輯一個播放清單：曲目順序、播放模式、新增曲目、刪除清單。 */
public final class PlaylistMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final Playlist playlist;
    private final Menu back;
    private int page;

    public PlaylistMenu(RegionBGM plugin, Playlist playlist, Menu back) {
        super(plugin, 6, plugin.messages().get("gui.playlist.title", "name", playlist.name));
        this.playlist = playlist;
        this.back = back;
    }

    boolean alive(Player p) {
        if (plugin.playlists().get(playlist.name) == playlist) {
            return true;
        }
        plugin.messages().send(p, "playlist.not-found", "name", playlist.name);
        back.open(p);
        return false;
    }

    Playlist playlist() {
        return playlist;
    }

    @Override
    protected void build() {
        int pages = Math.max(1, (playlist.tracks.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= playlist.tracks.size()) {
                break;
            }
            set(i, trackIcon(plugin, playlist.tracks.get(idx), idx + 1, "gui.playlist.track-click"), p -> {
                if (alive(p) && idx < playlist.tracks.size()) {
                    new TrackMenu(plugin, this, idx).open(p);
                }
            });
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
        set(47, button(Material.REPEATER, "gui.playlist.mode", "mode", text("mode." + playlist.mode.id())), p -> {
            if (alive(p)) {
                playlist.mode = playlist.mode.next();
                plugin.playlists().markDirty(playlist);
                redraw();
            }
        });
        set(49, button(Material.EMERALD, "gui.playlist.add"), p -> {
            if (alive(p)) {
                new LibraryMenu(plugin, this, this).open(p);
            }
        });
        set(51, button(Material.LAVA_BUCKET, "gui.playlist.delete"), p -> {
            if (alive(p)) {
                new ConfirmMenu(plugin, text("gui.confirm.delete-playlist", "name", playlist.name), q -> {
                    RegionActions.deletePlaylist(plugin, q, playlist.name);
                    back.open(q);
                }, this).open(p);
            }
        });
    }

    /** 曲目圖示：自訂音樂是音符盒、原版是唱片，找不到或不知道長度的顯示屏障。 */
    static ItemStack trackIcon(RegionBGM plugin, String entry, int number, String clickKey) {
        Track t = plugin.library().resolve(entry);
        String name = plugin.messages().get("gui.track.name", "number", number, "track", TrackLibrary.display(entry));
        if (t == null) {
            return icon(Material.BARRIER, name, concat(plugin.messages().list("gui.track.invalid"), plugin.messages().list(clickKey)));
        }
        long s = Math.round(t.seconds());
        return icon(t.custom() ? Material.NOTE_BLOCK : Material.MUSIC_DISC_13, name,
                concat(plugin.messages().list("gui.track.lore", "length", s / 60 + ":" + String.format("%02d", s % 60),
                        "type", plugin.messages().get(t.custom() ? "gui.track.custom" : "gui.track.vanilla")),
                        plugin.messages().list(clickKey)));
    }
}
