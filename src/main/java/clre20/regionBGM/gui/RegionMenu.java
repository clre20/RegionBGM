package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.command.RegionActions;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.util.Gap;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Locale;

/** 編輯一個區域：範圍、優先度、音量滑桿、曲間空檔、時段規則、刪除。 */
public final class RegionMenu extends Menu {

    /** 介面裡可以切換的音量滑桿（null = 用 config 的預設）。 */
    private static final Sound.Source[] CATEGORIES = {null, Sound.Source.MUSIC, Sound.Source.RECORD,
            Sound.Source.AMBIENT, Sound.Source.WEATHER, Sound.Source.MASTER};

    private final Region region;

    public RegionMenu(RegionBGM plugin, Region region) {
        super(plugin, 4, plugin.messages().get("gui.region.title", "name", region.name));
        this.region = region;
    }

    static String categoryName(RegionBGM plugin, Region r) {
        if (r.category == null) {
            return plugin.messages().get("gui.region.category-default",
                    "category", plugin.messages().get("category." + plugin.config().defaultCategory().name().toLowerCase(Locale.ROOT)));
        }
        return plugin.messages().get("category." + r.category.name().toLowerCase(Locale.ROOT));
    }

    private boolean alive(Player p) {
        if (plugin.regions().get(region.name) == region) {
            return true;
        }
        plugin.messages().send(p, "region.not-found", "name", region.name);
        new MainMenu(plugin).open(p);
        return false;
    }

    private void changed(boolean geometry) {
        region.changed();
        plugin.regions().markDirty(region);
        if (geometry) {
            plugin.regionsChanged();
        }
    }

    @Override
    protected void build() {
        String range = region.wholeWorld ? text("gui.region.whole-world")
                : text("gui.region.range", "from", region.minX + ", " + region.minY + ", " + region.minZ,
                "to", region.maxX + ", " + region.maxY + ", " + region.maxZ);
        String gap = region.gap == null ? text("gui.region.gap-default", "gap", plugin.config().defaultGap()) : region.gap.toString();
        set(4, button(Material.JUKEBOX, "gui.region.info", "name", region.name, "world", region.world, "range", range,
                "priority", region.priority, "category", categoryName(plugin, region), "gap", gap), null);

        set(10, button(Material.LIME_DYE, "gui.region.corner1"), p -> corner(p, true));
        set(11, button(Material.ORANGE_DYE, "gui.region.corner2"), p -> corner(p, false));
        set(12, button(region.wholeWorld ? Material.GRASS_BLOCK : Material.STONE, "gui.region.whole-toggle",
                "state", text(region.wholeWorld ? "gui.common.enabled" : "gui.common.disabled")), p -> {
            if (!alive(p)) {
                return;
            }
            region.wholeWorld = !region.wholeWorld;
            changed(true);
            redraw();
        });
        set(14, button(Material.COMPARATOR, "gui.region.priority", "priority", region.priority), p -> {
            if (alive(p)) {
                ask(p, "input.priority", input -> {
                    try {
                        int v = Integer.parseInt(input.trim());
                        if (v < -1000 || v > 1000) {
                            throw new NumberFormatException();
                        }
                        region.priority = v;
                        changed(true);
                    } catch (NumberFormatException e) {
                        plugin.messages().send(p, "input.bad-number", "min", -1000, "max", 1000);
                    }
                }, this);
            }
        });
        set(15, button(Material.NOTE_BLOCK, "gui.region.category", "category", categoryName(plugin, region)), p -> {
            if (!alive(p)) {
                return;
            }
            int i = 0;
            for (int k = 0; k < CATEGORIES.length; k++) {
                if (CATEGORIES[k] == region.category) {
                    i = k;
                    break;
                }
            }
            region.category = CATEGORIES[(i + 1) % CATEGORIES.length];
            changed(false);
            redraw();
        });
        set(16, button(Material.CLOCK, "gui.region.gap", "gap", gap), p -> {
            if (alive(p)) {
                ask(p, "input.gap", input -> {
                    String t = input.trim();
                    if (t.equals("-")) {
                        region.gap = null;
                        changed(false);
                        return;
                    }
                    Gap g = Gap.parse(t);
                    if (g == null) {
                        plugin.messages().send(p, "input.bad-gap");
                        return;
                    }
                    region.gap = g;
                    changed(false);
                }, this);
            }
        });
        set(20, button(Material.WRITABLE_BOOK, "gui.region.rules", "count", region.rules.size()), p -> {
            if (alive(p)) {
                new RuleListMenu(plugin, region, this).open(p);
            }
        });
        set(24, button(Material.LAVA_BUCKET, "gui.region.delete"), p -> {
            if (alive(p)) {
                new ConfirmMenu(plugin, text("gui.confirm.delete-region", "name", region.name), q -> {
                    RegionActions.deleteRegion(plugin, q, region.name);
                    new MainMenu(plugin).open(q);
                }, this).open(p);
            }
        });
        set(31, button(Material.ARROW, "gui.common.back"), p -> new MainMenu(plugin).open(p));
    }

    /** 把一個角落設成玩家站的位置；在別的世界時兩個角落都設成這裡。 */
    private void corner(Player p, boolean first) {
        if (!alive(p)) {
            return;
        }
        Location loc = p.getLocation();
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        String world = loc.getWorld().getName();
        if (!world.equals(region.world)) {
            region.world = world;
            region.setCorners(x, y, z, x, y, z);
        } else if (first) {
            region.setCorners(x, y, z, region.maxX, region.maxY, region.maxZ);
        } else {
            region.setCorners(region.minX, region.minY, region.minZ, x, y, z);
        }
        region.wholeWorld = false;
        changed(true);
        plugin.messages().send(p, "region.corner-set", "x", x, "y", y, "z", z);
        redraw();
    }
}
