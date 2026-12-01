package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import clre20.regionBGM.region.RegionStore;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 區域的時段規則列表：由上往下找，第一條符合的生效。 */
public final class RuleListMenu extends Menu {

    private final Region region;
    private final Menu back;

    public RuleListMenu(RegionBGM plugin, Region region, Menu back) {
        super(plugin, 6, plugin.messages().get("gui.rules.title", "name", region.name));
        this.region = region;
        this.back = back;
    }

    @Override
    protected void build() {
        for (int i = 0; i < region.rules.size() && i < 45; i++) {
            int index = i;
            set(i, ruleIcon(plugin, region.rules.get(i), i + 1), p -> new RuleMenu(plugin, region, index, this).open(p));
        }
        set(45, button(Material.ARROW, "gui.common.back"), back::open);
        set(49, button(Material.EMERALD, "gui.rules.add"), p -> {
            if (region.rules.size() >= RegionStore.MAX_RULES) {
                plugin.messages().send(p, "rule.too-many", "max", RegionStore.MAX_RULES);
                return;
            }
            region.rules.add(new Rule());
            region.changed();
            plugin.regions().markDirty(region);
            new RuleMenu(plugin, region, region.rules.size() - 1, this).open(p);
        });
        set(53, button(Material.KNOWLEDGE_BOOK, "gui.rules.help"), null);
    }

    static ItemStack ruleIcon(RegionBGM plugin, Rule rule, int number) {
        List<String> lore = new ArrayList<>(describe(plugin, rule));
        lore.addAll(plugin.messages().list("gui.rules.click"));
        Material m = rule.silent ? Material.BARRIER : rule.playlists.isEmpty() ? Material.GRAY_DYE : Material.MUSIC_DISC_CAT;
        return icon(m, plugin.messages().get("gui.rules.rule-name", "number", number), lore);
    }

    /** 規則的說明（播放清單、條件）。 */
    static List<String> describe(RegionBGM plugin, Rule rule) {
        String playlists;
        if (rule.silent) {
            playlists = plugin.messages().get("gui.rules.silent");
        } else if (rule.playlists.isEmpty()) {
            playlists = plugin.messages().get("gui.rules.no-playlist");
        } else {
            List<String> names = new ArrayList<>();
            for (String n : rule.playlists) {
                names.add(plugin.playlists().get(n) == null ? plugin.messages().get("gui.rules.missing", "name", n) : n);
            }
            playlists = String.join(", ", names);
        }
        String any = plugin.messages().get("gui.rules.any");
        return plugin.messages().list("gui.rules.lore", "playlists", playlists,
                "game", rule.gameTime == null ? any : rule.gameTime.toString(),
                "real", rule.realTime == null ? any : rule.realTime.toString());
    }
}
