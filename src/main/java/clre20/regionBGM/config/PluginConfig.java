package clre20.regionBGM.config;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.util.Gap;
import net.kyori.adventure.sound.Sound;
import org.bukkit.configuration.file.YamlConfiguration;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;

/** config.yml：讀取時一律有預設值，數值超出範圍時自動夾回合理範圍。 */
public final class PluginConfig {

    private final RegionBGM plugin;
    private int lastFilled;

    private String prefix = "";
    private boolean updateCheckOnStartup = true;
    private boolean updateNotifyOnJoin = true;
    private int checkIntervalTicks = 10;
    private int joinDelaySeconds = 3;
    private int switchDelaySeconds = 1;
    private Gap defaultGap = new Gap(20, 60);
    private Sound.Source defaultCategory = Sound.Source.MUSIC;
    private ZoneId zone = ZoneId.systemDefault();
    private boolean stopVanillaOnStart = true;
    private int stopVanillaIntervalSeconds = 15;
    private boolean silenceVanillaWithPack;
    private boolean useMcPackHub = true;
    private String bedrockCategory = "music";
    private String cancelWord = "取消";
    private int inputTimeoutSeconds = 60;
    private String badZone;

    public PluginConfig(RegionBGM plugin) {
        this.plugin = plugin;
    }

    public void load() {
        YamlFiles.Loaded loaded = YamlFiles.load(plugin, "config.yml", null,
                (file, reason) -> plugin.getLogger().warning(plugin.messages().console("file-save-failed", "file", file, "reason", reason)));
        lastFilled = loaded.filled();
        YamlConfiguration c = loaded.yaml();

        prefix = c.getString("prefix", "");
        updateCheckOnStartup = c.getBoolean("update-checker.check-on-startup", true);
        updateNotifyOnJoin = c.getBoolean("update-checker.notify-on-join", true);
        checkIntervalTicks = clamp(c.getInt("playback.check-interval-ticks", 10), 5, 200);
        joinDelaySeconds = clamp(c.getInt("playback.join-delay-seconds", 3), 0, 300);
        switchDelaySeconds = clamp(c.getInt("playback.switch-delay-seconds", 1), 0, 60);
        Gap gap = Gap.parse(c.getString("playback.default-gap", "20-60"));
        defaultGap = gap == null ? new Gap(20, 60) : gap;
        Sound.Source cat = category(c.getString("playback.default-category", "music"));
        defaultCategory = cat == null ? Sound.Source.MUSIC : cat;
        String z = c.getString("playback.time-zone", "");
        badZone = null;
        zone = ZoneId.systemDefault();
        if (z != null && !z.isBlank()) {
            try {
                zone = ZoneId.of(z.trim());
            } catch (DateTimeException e) {
                badZone = z;
            }
        }
        stopVanillaOnStart = c.getBoolean("vanilla-music.stop-on-start", true);
        stopVanillaIntervalSeconds = clamp(c.getInt("vanilla-music.stop-interval-seconds", 15), 0, 3600);
        silenceVanillaWithPack = c.getBoolean("vanilla-music.silence-with-pack", false);
        useMcPackHub = c.getBoolean("pack.use-mcpackhub", true);
        String bc = c.getString("pack.bedrock-category", "music").toLowerCase(Locale.ROOT);
        bedrockCategory = bc.equals("record") ? "record" : "music";
        cancelWord = c.getString("gui.cancel-word", "取消");
        inputTimeoutSeconds = clamp(c.getInt("gui.input-timeout-seconds", 60), 10, 600);
    }

    /** 音量滑桿名稱轉成 Adventure 的類別；不認得時回傳 null。 */
    public static Sound.Source category(String name) {
        if (name == null) {
            return null;
        }
        String n = name.trim().toUpperCase(Locale.ROOT);
        if (n.equals("RECORDS")) {
            n = "RECORD";
        }
        try {
            return Sound.Source.valueOf(n);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public int lastFilled() { return lastFilled; }
    public String prefix() { return prefix; }
    public boolean updateCheckOnStartup() { return updateCheckOnStartup; }
    public boolean updateNotifyOnJoin() { return updateNotifyOnJoin; }
    public int checkIntervalTicks() { return checkIntervalTicks; }
    public int joinDelaySeconds() { return joinDelaySeconds; }
    public int switchDelaySeconds() { return switchDelaySeconds; }
    public Gap defaultGap() { return defaultGap; }
    public Sound.Source defaultCategory() { return defaultCategory; }
    public ZoneId zone() { return zone; }
    /** 設定了但無法辨識的時區（給後台警告用），沒有問題時為 null。 */
    public String badZone() { return badZone; }
    public boolean stopVanillaOnStart() { return stopVanillaOnStart; }
    public int stopVanillaIntervalSeconds() { return stopVanillaIntervalSeconds; }
    public boolean silenceVanillaWithPack() { return silenceVanillaWithPack; }
    public boolean useMcPackHub() { return useMcPackHub; }
    public String bedrockCategory() { return bedrockCategory; }
    public String cancelWord() { return cancelWord; }
    public int inputTimeoutSeconds() { return inputTimeoutSeconds; }
}
