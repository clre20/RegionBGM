package clre20.regionBGM.region;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.config.PluginConfig;
import clre20.regionBGM.model.Region;
import clre20.regionBGM.model.Rule;
import clre20.regionBGM.util.Gap;
import clre20.regionBGM.util.GameTime;
import clre20.regionBGM.util.RealTime;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** regions/ 資料夾：每個區域一個 .yml。 */
public final class RegionStore extends FolderStore<Region> {

    public static final int MAX_RULES = 45;

    public RegionStore(RegionBGM plugin) {
        super(plugin, "regions");
    }

    @Override
    protected String nameOf(Region item) {
        return item.name;
    }

    @Override
    protected Region parse(String name, YamlConfiguration y) {
        Region r = new Region(name);
        r.world = y.getString("world", "world");
        r.wholeWorld = y.getBoolean("whole-world", false);
        r.setCorners(y.getInt("min.x"), y.getInt("min.y"), y.getInt("min.z"),
                y.getInt("max.x"), y.getInt("max.y"), y.getInt("max.z"));
        r.priority = y.getInt("priority", 0);
        String cat = y.getString("category", "");
        r.category = cat == null || cat.isBlank() ? null : PluginConfig.category(cat);
        String gap = y.getString("gap", "");
        r.gap = gap == null || gap.isBlank() ? null : Gap.parse(gap);
        for (Map<?, ?> m : y.getMapList("rules")) {
            if (r.rules.size() >= MAX_RULES) {
                break;
            }
            Rule rule = new Rule();
            Object pl = m.get("playlists");
            if (pl instanceof List<?> list) {
                for (Object o : list) {
                    if (o != null) {
                        rule.playlists.add(String.valueOf(o));
                    }
                }
            } else if (pl != null) {
                rule.playlists.add(String.valueOf(pl));
            }
            rule.silent = Boolean.TRUE.equals(m.get("silent"));
            Object gt = m.get("game-time");
            rule.gameTime = gt == null ? null : GameTime.parse(String.valueOf(gt));
            Object rt = m.get("real-time");
            rule.realTime = rt == null ? null : RealTime.parse(String.valueOf(rt));
            r.rules.add(rule);
        }
        return r;
    }

    @Override
    protected void write(Region r, YamlConfiguration y) {
        y.options().setHeader(List.of(
                "RegionBGM 區域。建議用 /bgm 的箱子介面編輯，手動修改後請執行 /bgm reload。",
                "rules 由上往下找，第一條符合的生效；都不符合時沒有配樂。",
                "game-time：遊戲時間 tick（0 = 早上 6 點、13000 = 入夜），例如 13000-1000；",
                "real-time：現實時間，例如 02:00-06:00；silent: true = 這段時間不播。"));
        y.set("world", r.world);
        y.set("whole-world", r.wholeWorld);
        y.set("min.x", r.minX);
        y.set("min.y", r.minY);
        y.set("min.z", r.minZ);
        y.set("max.x", r.maxX);
        y.set("max.y", r.maxY);
        y.set("max.z", r.maxZ);
        y.set("priority", r.priority);
        y.set("category", r.category == null ? "" : r.category.name().toLowerCase(Locale.ROOT));
        y.set("gap", r.gap == null ? "" : r.gap.toString());
        List<Map<String, Object>> rules = new ArrayList<>();
        for (Rule rule : r.rules) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("playlists", new ArrayList<>(rule.playlists));
            if (rule.silent) {
                m.put("silent", true);
            }
            if (rule.gameTime != null) {
                m.put("game-time", rule.gameTime.toString());
            }
            if (rule.realTime != null) {
                m.put("real-time", rule.realTime.toString());
            }
            rules.add(m);
        }
        y.set("rules", rules);
    }
}
