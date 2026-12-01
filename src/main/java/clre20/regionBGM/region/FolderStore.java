package clre20.regionBGM.region;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.util.Names;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * 一個資料夾一筆一個 .yml（可用子資料夾分類，最多 3 層）。
 * 讀檔在 I/O 執行緒、解析在主執行緒；修改只標記，定時（與關服時）把有變的寫回。
 */
abstract class FolderStore<T> {

    protected final RegionBGM plugin;
    private final File folder;
    private final Map<String, T> items = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Set<String> dirty = new LinkedHashSet<>();
    private final Set<String> deleted = new LinkedHashSet<>();

    FolderStore(RegionBGM plugin, String folderName) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), folderName);
    }

    protected abstract T parse(String name, YamlConfiguration y);

    protected abstract void write(T item, YamlConfiguration y);

    protected abstract String nameOf(T item);

    public File folder() {
        return folder;
    }

    /** 在 I/O 執行緒讀檔，完成後在主執行緒取代記憶體內容；回傳讀不了的檔案。 */
    public CompletableFuture<List<String>> load() {
        CompletableFuture<Map<String, String>> read = new CompletableFuture<>();
        plugin.io().execute(() -> {
            try {
                read.complete(readAll());
            } catch (Throwable t) {
                read.completeExceptionally(t);
            }
        });
        CompletableFuture<List<String>> done = new CompletableFuture<>();
        read.whenComplete((files, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            List<String> bad = new ArrayList<>();
            if (err != null) {
                bad.add(folder.getName() + " (" + err.getMessage() + ")");
                done.complete(bad);
                return;
            }
            items.clear();
            dirty.clear();
            deleted.clear();
            for (Map.Entry<String, String> e : files.entrySet()) {
                try {
                    YamlConfiguration y = new YamlConfiguration();
                    y.loadFromString(e.getValue());
                    items.put(e.getKey(), parse(e.getKey(), y));
                } catch (InvalidConfigurationException | RuntimeException ex) {
                    bad.add(folder.getName() + "/" + e.getKey() + ".yml");
                }
            }
            done.complete(bad);
        }));
        return done;
    }

    private Map<String, String> readAll() throws IOException {
        Map<String, String> out = new TreeMap<>();
        Path root = folder.toPath();
        Files.createDirectories(root);
        List<Path> files;
        try (Stream<Path> s = Files.walk(root, 3)) {
            files = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
                    .sorted().toList();
        }
        for (Path p : files) {
            if (out.size() >= 2000) {
                break;
            }
            String rel = root.relativize(p).toString().replace('\\', '/');
            String name = rel.substring(0, rel.length() - 4);
            if (Names.valid(name)) {
                out.put(name, Files.readString(p, StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    public T get(String name) {
        return name == null ? null : items.get(name);
    }

    public Collection<T> all() {
        return items.values();
    }

    public List<String> names() {
        return new ArrayList<>(items.keySet());
    }

    /** 新增或取代；名稱不合法時回傳 false。 */
    public boolean put(T item) {
        String name = nameOf(item);
        if (Names.file(folder, name) == null) {
            return false;
        }
        items.put(name, item);
        deleted.remove(name);
        dirty.add(name);
        return true;
    }

    public void markDirty(T item) {
        dirty.add(nameOf(item));
    }

    public boolean remove(String name) {
        T removed = items.remove(name);
        if (removed == null) {
            return false;
        }
        String real = nameOf(removed);
        dirty.remove(real);
        deleted.add(real);
        return true;
    }

    /** 把有變的寫回（主執行緒整理內容，I/O 執行緒寫檔）。 */
    public void flush() {
        if (dirty.isEmpty() && deleted.isEmpty()) {
            return;
        }
        List<String[]> writes = new ArrayList<>();
        for (String name : dirty) {
            T item = items.get(name);
            if (item != null) {
                YamlConfiguration y = new YamlConfiguration();
                write(item, y);
                writes.add(new String[]{name, y.saveToString()});
            }
        }
        List<String> removes = new ArrayList<>(deleted);
        dirty.clear();
        deleted.clear();
        plugin.io().execute(() -> {
            for (String name : removes) {
                File f = Names.file(folder, name);
                if (f != null && f.exists() && !f.delete()) {
                    plugin.getLogger().warning(plugin.messages().console("file-delete-failed", "file", folder.getName() + "/" + name + ".yml"));
                }
            }
            for (String[] w : writes) {
                writeFile(w[0], w[1]);
            }
        });
    }

    private void writeFile(String name, String content) {
        File f = Names.file(folder, name);
        if (f == null) {
            return;
        }
        try {
            Files.createDirectories(f.getParentFile().toPath());
            Path tmp = f.toPath().resolveSibling(f.getName() + ".tmp");
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(tmp, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().warning(plugin.messages().console("file-save-failed", "file", folder.getName() + "/" + name + ".yml",
                    "reason", e.getMessage()));
            // 寫入失敗：下次定時存檔再試
            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (items.containsKey(name)) {
                        dirty.add(name);
                    }
                });
            }
        }
    }
}
