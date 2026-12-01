package clre20.regionBGM.music;

import clre20.regionBGM.RegionBGM;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * 音樂庫：sounds/ 資料夾裡的自訂 .ogg（可用子資料夾分類），以及原版唱片。
 * 掃描在 I/O 執行緒進行，結果在主執行緒換上；播放時只查記憶體。
 */
public final class TrackLibrary {

    public static final String NS = "regionbgm";
    public static final String CUSTOM = "custom:";
    private static final int MAX_FILES = 500;

    /** 原版唱片長度（秒）；長度不在表裡的原版音效要在播放清單用 |秒數 指定。 */
    private static final Map<String, Integer> DISCS = new LinkedHashMap<>();

    static {
        DISCS.put("music_disc.13", 178);
        DISCS.put("music_disc.cat", 185);
        DISCS.put("music_disc.blocks", 345);
        DISCS.put("music_disc.chirp", 185);
        DISCS.put("music_disc.far", 174);
        DISCS.put("music_disc.mall", 197);
        DISCS.put("music_disc.mellohi", 96);
        DISCS.put("music_disc.stal", 150);
        DISCS.put("music_disc.strad", 188);
        DISCS.put("music_disc.ward", 251);
        DISCS.put("music_disc.11", 71);
        DISCS.put("music_disc.wait", 238);
        DISCS.put("music_disc.otherside", 195);
        DISCS.put("music_disc.5", 178);
        DISCS.put("music_disc.pigstep", 149);
        DISCS.put("music_disc.relic", 218);
        DISCS.put("music_disc.creator", 176);
        DISCS.put("music_disc.creator_music_box", 73);
        DISCS.put("music_disc.precipice", 299);
        DISCS.put("music_disc.tears", 175);
        DISCS.put("music_disc.lava_chicken", 135);
    }

    /** sounds/ 裡的一個音檔。id = 路徑雜湊（材質包裡的檔名與音效名稱用它，避免中文路徑）。 */
    public record CustomFile(String path, String id, File file, OggInfo info, String error) {
        public boolean valid() {
            return info != null;
        }

        public String ref() {
            return CUSTOM + path;
        }
    }

    private final RegionBGM plugin;
    private final File folder;
    private volatile Map<String, CustomFile> custom = Map.of();
    private List<Key> vanillaMusic = List.of();

    public TrackLibrary(RegionBGM plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "sounds");
    }

    public File folder() {
        return folder;
    }

    /** 在 I/O 執行緒掃描，完成後在主執行緒換上。 */
    public CompletableFuture<Void> scan() {
        CompletableFuture<Map<String, CustomFile>> read = new CompletableFuture<>();
        plugin.io().execute(() -> {
            try {
                read.complete(scanNow());
            } catch (Throwable t) {
                read.completeExceptionally(t);
            }
        });
        CompletableFuture<Void> done = new CompletableFuture<>();
        read.whenComplete((map, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                plugin.getLogger().warning(plugin.messages().console("scan-failed", "reason", err.getMessage()));
            } else {
                custom = map;
                for (CustomFile f : map.values()) {
                    if (!f.valid()) {
                        plugin.getLogger().warning(plugin.messages().console("sound-invalid", "file", f.path() + ".ogg",
                                "reason", plugin.messages().get(f.error())));
                    }
                }
            }
            done.complete(null);
        }));
        return done;
    }

    private Map<String, CustomFile> scanNow() throws IOException {
        Path root = folder.toPath();
        Files.createDirectories(root);
        List<Path> files;
        try (Stream<Path> s = Files.walk(root, 4)) {
            files = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg"))
                    .sorted().limit(MAX_FILES).toList();
        }
        Map<String, CustomFile> out = new LinkedHashMap<>();
        for (Path p : files) {
            String rel = root.relativize(p).toString().replace('\\', '/');
            String path = rel.substring(0, rel.length() - 4);
            OggInfo info = null;
            String error = null;
            try {
                info = OggInfo.read(p.toFile());
            } catch (IOException e) {
                error = e.getMessage();
            }
            out.put(CUSTOM + path, new CustomFile(path, hash(path), p.toFile(), info, error));
        }
        return Collections.unmodifiableMap(out);
    }

    private static String hash(String path) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(path.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(Character.forDigit((d[i] >> 4) & 0xF, 16)).append(Character.forDigit(d[i] & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<CustomFile> customFiles() {
        return new ArrayList<>(custom.values());
    }

    /** 原版唱片（伺服器版本有的才列出）。 */
    public List<String> discs() {
        List<String> out = new ArrayList<>();
        for (String k : DISCS.keySet()) {
            if (Registry.SOUNDS.get(NamespacedKey.minecraft(k)) != null) {
                out.add("minecraft:" + k);
            }
        }
        return out;
    }

    /** 原版背景音樂的音效（music.*，不含標題畫面），停止與無聲材質包用。 */
    public List<Key> vanillaMusic() {
        if (vanillaMusic.isEmpty()) {
            List<Key> out = new ArrayList<>();
            for (Sound s : Registry.SOUNDS) {
                NamespacedKey k = s.getKey();
                if (k.getNamespace().equals("minecraft") && k.getKey().startsWith("music.") && !k.getKey().startsWith("music.menu")) {
                    out.add(Key.key("minecraft", k.getKey()));
                }
            }
            vanillaMusic = List.copyOf(out);
        }
        return vanillaMusic;
    }

    /**
     * 播放清單裡的一項轉成可播放的曲目；找不到、音檔有問題或不知道長度時回傳 null。
     * 寫法：custom:路徑、minecraft:music_disc.cat、minecraft:music.xxx|秒數。
     */
    public Track resolve(String entry) {
        if (entry == null) {
            return null;
        }
        String ref = entry.trim();
        Double length = null;
        int bar = ref.lastIndexOf('|');
        if (bar > 0) {
            try {
                length = Double.parseDouble(ref.substring(bar + 1).trim());
            } catch (NumberFormatException e) {
                return null;
            }
            ref = ref.substring(0, bar).trim();
            if (length <= 0 || length > 3600) {
                return null;
            }
        }
        if (ref.startsWith(CUSTOM)) {
            CustomFile f = custom.get(ref);
            if (f == null || !f.valid()) {
                return null;
            }
            return new Track(ref, Key.key(NS, "track." + f.id()), length != null ? length : f.info().seconds(), true);
        }
        NamespacedKey key = NamespacedKey.fromString(ref.toLowerCase(Locale.ROOT));
        if (key == null || Registry.SOUNDS.get(key) == null) {
            return null;
        }
        if (length == null && key.getNamespace().equals("minecraft")) {
            Integer d = DISCS.get(key.getKey());
            length = d == null ? null : d.doubleValue();
        }
        if (length == null) {
            return null;
        }
        return new Track(ref, Key.key(key.getNamespace(), key.getKey()), length, false);
    }

    /** 顯示用名稱：自訂音樂顯示路徑，原版去掉 minecraft:。 */
    public static String display(String entry) {
        String s = entry == null ? "" : entry;
        if (s.startsWith(CUSTOM)) {
            return s.substring(CUSTOM.length());
        }
        return s.startsWith("minecraft:") ? s.substring("minecraft:".length()) : s;
    }
}
