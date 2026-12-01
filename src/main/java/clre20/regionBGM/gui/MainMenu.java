package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.command.RegionActions;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.region.RegionIndex;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** 主選單：區域列表、新增區域、播放清單、音樂庫。 */
public final class MainMenu extends Menu {

    private static final int PER_PAGE = 45;
    private int page;

    public MainMenu(RegionBGM plugin) {
        super(plugin, 6, plugin.messages().get("gui.main.title"));
    }

    @Override
    protected void build() {
        List<Region> list = new ArrayList<>(plugin.regions().all());
        list.sort(RegionIndex.ORDER);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= list.size()) {
                break;
            }
            Region r = list.get(idx);
            set(i, regionIcon(r), p -> new RegionMenu(plugin, r).open(p));
        }
        if (page > 0) {
            set(45, button(Material.ARROW, "gui.common.prev"), p -> {
                page--;
                redraw();
            });
        }
        if (page < pages - 1) {
            set(53, button(Material.ARROW, "gui.common.next"), p -> {
                page++;
                redraw();
            });
        }
        set(47, button(Material.EMERALD, "gui.main.create"), p -> ask(p, "input.region-name", input -> {
            Region r = RegionActions.createRegion(plugin, p, input.trim(), null);
            if (r != null) {
                plugin.flush();
            }
        }, this));
        set(49, button(Material.BOOK, "gui.main.playlists", "count", plugin.playlists().all().size()),
                p -> new PlaylistListMenu(plugin, this).open(p));
        set(51, button(Material.NOTE_BLOCK, "gui.main.library", "count", plugin.library().customFiles().size()),
                p -> new LibraryMenu(plugin, null, this).open(p));
    }

    private org.bukkit.inventory.ItemStack regionIcon(Region r) {
        String range = r.wholeWorld ? text("gui.region.whole-world")
                : text("gui.region.range", "from", r.minX + ", " + r.minY + ", " + r.minZ, "to", r.maxX + ", " + r.maxY + ", " + r.maxZ);
        return icon(r.wholeWorld ? Material.GRASS_BLOCK : Material.JUKEBOX, text("gui.main.region.name", "name", r.name),
                lines("gui.main.region.lore", "world", r.world, "range", range, "priority", r.priority,
                        "rules", r.rules.size(), "category", RegionMenu.categoryName(plugin, r)));
    }
}
