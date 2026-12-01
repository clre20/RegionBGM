package clre20.regionBGM.gui;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import clre20.regionBGM.util.GameTime;
import clre20.regionBGM.util.RealTime;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Collections;

/** 編輯一條時段規則：播放清單、無配樂、遊戲時段、現實時段、順序、刪除。 */
public final class RuleMenu extends Menu {

    private final Region region;
    private int index;
    private final RuleListMenu back;

    public RuleMenu(RegionBGM plugin, Region region, int index, RuleListMenu back) {
        super(plugin, 4, plugin.messages().get("gui.rule.title", "name", region.name, "number", index + 1));
        this.region = region;
        this.index = index;
        this.back = back;
    }

    /** 規則還在嗎（可能被別的管理員刪掉）。 */
    private Rule rule(Player p) {
        if (plugin.regions().get(region.name) != region || index >= region.rules.size()) {
            plugin.messages().send(p, "rule.gone");
            back.open(p);
            return null;
        }
        return region.rules.get(index);
    }

    private void changed() {
        region.changed();
        plugin.regions().markDirty(region);
    }

    @Override
    protected void build() {
        if (index >= region.rules.size()) {
            return;
        }
        Rule rule = region.rules.get(index);
        set(4, icon(Material.MUSIC_DISC_CAT, text("gui.rules.rule-name", "number", index + 1),
                RuleListMenu.describe(plugin, rule)), null);
        set(10, button(Material.BOOK, "gui.rule.playlists", "count", rule.playlists.size()), p -> {
            if (rule(p) != null) {
                new PlaylistPickerMenu(plugin, region, rule, this).open(p);
            }
        });
        set(12, button(rule.silent ? Material.BARRIER : Material.NOTE_BLOCK, "gui.rule.silent",
                "state", text(rule.silent ? "gui.common.enabled" : "gui.common.disabled")), p -> {
            Rule r = rule(p);
            if (r != null) {
                r.silent = !r.silent;
                changed();
                redraw();
            }
        });
        String any = text("gui.rules.any");
        set(14, button(Material.CLOCK, "gui.rule.game-time", "value", rule.gameTime == null ? any : rule.gameTime.toString()), p -> {
            if (rule(p) != null) {
                ask(p, "input.game-time", input -> {
                    Rule r = rule(p);
                    if (r == null) {
                        return;
                    }
                    if (input.trim().equals("-")) {
                        r.gameTime = null;
                    } else {
                        GameTime g = GameTime.parse(input);
                        if (g == null) {
                            plugin.messages().send(p, "input.bad-game-time");
                            return;
                        }
                        r.gameTime = g;
                    }
                    changed();
                }, this);
            }
        });
        set(16, button(Material.SUNFLOWER, "gui.rule.real-time", "value", rule.realTime == null ? any : rule.realTime.toString(),
                "zone", plugin.config().zone().getId()), p -> {
            if (rule(p) != null) {
                ask(p, "input.real-time", input -> {
                    Rule r = rule(p);
                    if (r == null) {
                        return;
                    }
                    if (input.trim().equals("-")) {
                        r.realTime = null;
                    } else {
                        RealTime t = RealTime.parse(input);
                        if (t == null) {
                            plugin.messages().send(p, "input.bad-real-time");
                            return;
                        }
                        r.realTime = t;
                    }
                    changed();
                }, this, "zone", plugin.config().zone().getId());
            }
        });
        set(20, button(Material.SPECTRAL_ARROW, "gui.rule.up"), p -> move(p, -1));
        set(22, button(Material.SPECTRAL_ARROW, "gui.rule.down"), p -> move(p, 1));
        set(24, button(Material.LAVA_BUCKET, "gui.rule.delete"), p -> {
            if (rule(p) != null) {
                region.rules.remove(index);
                changed();
                back.open(p);
            }
        });
        set(31, button(Material.ARROW, "gui.common.back"), back::open);
    }

    private void move(Player p, int delta) {
        if (rule(p) == null) {
            return;
        }
        int to = index + delta;
        if (to < 0 || to >= region.rules.size()) {
            return;
        }
        Collections.swap(region.rules, index, to);
        index = to;
        changed();
        redraw();
    }
}
