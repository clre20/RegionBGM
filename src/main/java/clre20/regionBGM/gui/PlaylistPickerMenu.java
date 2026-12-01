package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.command.RegionActions;
import clre20.regionBGM.model.Playlist;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 幫一條規則選播放清單：點一下加入（排在最後）或移除；多個清單會依序輪流播。 */
public final class PlaylistPickerMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final Region region;
    private final Rule rule;
    private final Menu back;
    private int page;

    public PlaylistPickerMenu(RegionBGM plugin, Region region, Rule rule, Menu back) {
        super(plugin, 6, plugin.messages().get("gui.picker.title"));
        this.region = region;
        this.rule = rule;
        this.back = back;
    }

    private void changed() {
        region.changed();
        plugin.regions().markDirty(region);
    }

    @Override
    protected void build() {
        List<String> names = plugin.playlists().names();
        // 規則裡有、但清單已被刪掉的也列出來，方便移除
        for (String n : rule.playlists) {
            if (plugin.playlists().get(n) == null && !names.contains(n)) {
                names.add(n);
            }
        }
        int pages = Math.max(1, (names.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= names.size()) {
                break;
            }
            String name = names.get(idx);
            set(i, entry(name), p -> {
                if (!rule.playlists.removeIf(n -> n.equalsIgnoreCase(name))) {
                    if (rule.playlists.size() >= 45) {
                        return;
                    }
                    rule.playlists.add(name);
                }
                changed();
                redraw();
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
        set(49, button(Material.EMERALD, "gui.picker.create"), p -> ask(p, "input.playlist-name", input -> {
            Playlist pl = RegionActions.createPlaylist(plugin, p, input.trim());
            if (pl != null && rule.playlists.size() < 45) {
                rule.playlists.add(pl.name);
                changed();
            }
        }, this));
    }

    private ItemStack entry(String name) {
        Playlist pl = plugin.playlists().get(name);
        int pos = -1;
        for (int i = 0; i < rule.playlists.size(); i++) {
            if (rule.playlists.get(i).equalsIgnoreCase(name)) {
                pos = i;
                break;
            }
        }
        List<String> lore = new ArrayList<>();
        if (pl == null) {
            lore.addAll(lines("gui.picker.missing"));
        } else {
            lore.addAll(lines("gui.picker.info", "count", pl.tracks.size(), "mode", text("mode." + pl.mode.id())));
        }
        lore.addAll(lines(pos >= 0 ? "gui.picker.selected" : "gui.picker.not-selected", "order", pos + 1));
        ItemStack item = icon(pos >= 0 ? Material.ENCHANTED_BOOK : Material.BOOK, text("gui.picker.name", "name", name), lore);
        return pos >= 0 ? glow(item) : item;
    }
}
