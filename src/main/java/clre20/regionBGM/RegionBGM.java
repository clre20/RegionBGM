package clre20.regionBGM;

import clre20.regionBGM.command.BgmCommand;
import clre20.regionBGM.command.Selections;
import clre20.regionBGM.config.Messages;
import clre20.regionBGM.config.PluginConfig;
import clre20.regionBGM.gui.ChatInput;
import clre20.regionBGM.gui.MenuListener;
import clre20.regionBGM.music.MusicService;
import clre20.regionBGM.music.TrackLibrary;
import clre20.regionBGM.pack.PackService;
import clre20.regionBGM.region.PlaylistStore;
import clre20.regionBGM.region.RegionIndex;
import clre20.regionBGM.region.RegionStore;
import clre20.regionBGM.update.UpdateChecker;
import clre20.regionBGM.update.UpdateNotifier;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class RegionBGM extends JavaPlugin {

    /** 定時把修改過的區域與播放清單寫回檔案（tick）。 */
    private static final long FLUSH_TICKS = 100L;

    private PluginConfig config;
    private Messages messages;
    private ExecutorService io;
    private RegionStore regions;
    private PlaylistStore playlists;
    private RegionIndex index;
    private TrackLibrary library;
    private PackService packs;
    private MusicService music;
    private ChatInput chat;
    private Selections selections;
    private UpdateChecker updates;
    private UpdateNotifier updateNotifier;
    private BukkitTask flushTask;

    @Override
    public void onEnable() {
        // 檔案讀寫與打包只用這一條背景執行緒
        io = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "RegionBGM-IO");
            t.setDaemon(true);
            return t;
        });
        messages = new Messages(this);
        config = new PluginConfig(this);
        loadFiles();

        regions = new RegionStore(this);
        playlists = new PlaylistStore(this);
        index = new RegionIndex();
        library = new TrackLibrary(this);
        packs = new PackService(this);
        music = new MusicService(this);
        chat = new ChatInput(this);
        selections = new Selections();
        updates = new UpdateChecker(getPluginMeta().getVersion());
        updateNotifier = new UpdateNotifier(this);

        register(packs, music, chat, selections, new MenuListener(this), updateNotifier);

        PluginCommand command = getCommand("regionbgm");
        if (command != null) {
            BgmCommand executor = new BgmCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        packs.connect();
        loadData().thenRun(() -> {
            music.start();
            getLogger().info(messages.console("enabled", "version", getPluginMeta().getVersion(),
                    "regions", regions.all().size(), "playlists", playlists.all().size(),
                    "sounds", library.customFiles().size()));
        });
        flushTask = getServer().getScheduler().runTaskTimer(this, this::flush, FLUSH_TICKS, FLUSH_TICKS);
        updateNotifier.startup();
    }

    @Override
    public void onDisable() {
        if (flushTask != null) {
            flushTask.cancel();
        }
        if (chat != null) {
            chat.clear();
        }
        MenuListener.closeAll(this);
        if (music != null) {
            music.shutdown();
        }
        if (regions != null) {
            flush();
        }
        if (io != null) {
            io.shutdown();
            try {
                if (!io.awaitTermination(20, TimeUnit.SECONDS)) {
                    getLogger().warning(messages.console("io-timeout"));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void register(Listener... listeners) {
        for (Listener l : listeners) {
            getServer().getPluginManager().registerEvents(l, this);
        }
    }

    /** 讀取 messages.yml 與 config.yml，缺少的項目自動補上。 */
    private void loadFiles() {
        messages.load();
        config.load();
        if (config.lastFilled() > 0) {
            getLogger().info(messages.console("config-filled", "count", config.lastFilled()));
        }
        if (messages.lastFilled() > 0) {
            getLogger().info(messages.console("messages-filled", "count", messages.lastFilled()));
        }
        if (config.badZone() != null) {
            getLogger().warning(messages.console("bad-zone", "zone", config.badZone()));
        }
    }

    /** 讀取區域、播放清單與音樂庫（I/O 執行緒），完成後在主執行緒建立索引並打包。 */
    private CompletableFuture<Void> loadData() {
        CompletableFuture<List<String>> r = regions.load();
        CompletableFuture<List<String>> p = playlists.load();
        CompletableFuture<Void> s = library.scan();
        // 三個都在主執行緒完成，所以這裡也在主執行緒執行
        return CompletableFuture.allOf(r, p, s).thenRun(() -> {
            for (String bad : r.join()) {
                getLogger().warning(messages.console("file-unreadable", "file", bad));
            }
            for (String bad : p.join()) {
                getLogger().warning(messages.console("file-unreadable", "file", bad));
            }
            index.rebuild(regions.all());
            packs.rebuild();
        });
    }

    /** /bgm reload：先存檔，再重新讀取全部。 */
    public CompletableFuture<Void> reload() {
        chat.clear();
        MenuListener.closeAll(this);
        flush();
        music.shutdown();
        loadFiles();
        packs.connect();
        return loadData().thenRun(() -> music.start());
    }

    /** 區域有新增、刪除或改範圍後呼叫。 */
    public void regionsChanged() {
        index.rebuild(regions.all());
    }

    /** 把修改過的區域與播放清單寫回檔案。 */
    public void flush() {
        regions.flush();
        playlists.flush();
    }

    public ExecutorService io() { return io; }
    public PluginConfig config() { return config; }
    public Messages messages() { return messages; }
    public RegionStore regions() { return regions; }
    public PlaylistStore playlists() { return playlists; }
    public RegionIndex index() { return index; }
    public TrackLibrary library() { return library; }
    public PackService packs() { return packs; }
    public MusicService music() { return music; }
    public ChatInput chat() { return chat; }
    public Selections selections() { return selections; }
    public UpdateChecker updates() { return updates; }
    public UpdateNotifier updateNotifier() { return updateNotifier; }
}
