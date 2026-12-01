package clre20.regionBGM.pack;

import clre20.regionBGM.RegionBGM;
import clre20.regionBGM.music.TrackLibrary;
import clre20.regionBGM.util.Text;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 自訂音樂與「原版背景音樂無聲」的材質包：打包後交給 MCPackHub 合併發送（Java 版與基岩版）。
 * 沒有 MCPackHub 時不打包，自訂音樂不會播放（玩家沒有音檔）。
 */
public final class PackService implements Listener {

    private final RegionBGM plugin;
    private volatile PackHubLink link;

    public PackService(RegionBGM plugin) {
        this.plugin = plugin;
    }

    /** 連上 MCPackHub 並宣告開機時要等我們的材質包（啟動、重載、MCPackHub 啟用時呼叫）。 */
    public void connect() {
        if (!plugin.config().useMcPackHub() || !Bukkit.getPluginManager().isPluginEnabled("MCPackHub")) {
            disconnect();
            return;
        }
        if (link == null) {
            try {
                link = PackHubBridge.create(plugin);
            } catch (LinkageError e) {
                link = null;
            }
            if (link != null) {
                link.expect();
            }
        }
    }

    private void disconnect() {
        PackHubLink l = link;
        link = null;
        if (l != null) {
            try {
                l.withdraw();
            } catch (LinkageError | RuntimeException ignored) {
                // MCPackHub 已先停用
            }
        }
    }

    public boolean connected() {
        return link != null;
    }

    /** 這位玩家聽得到自訂音樂嗎（基岩版由 MCPackHub 在登入時送出材質包）。 */
    public boolean ready(Player player, boolean bedrock) {
        PackHubLink l = link;
        if (l == null) {
            return false;
        }
        try {
            return bedrock || l.isLoaded(player);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    /** 依目前的音樂庫重新打包並提交（主執行緒呼叫，打包在 I/O 執行緒）。 */
    public void rebuild() {
        PackHubLink l = link;
        List<TrackLibrary.CustomFile> files = new ArrayList<>();
        for (TrackLibrary.CustomFile f : plugin.library().customFiles()) {
            if (f.valid()) {
                files.add(f);
            }
        }
        boolean silence = plugin.config().silenceVanillaWithPack();
        if (l == null) {
            if (!files.isEmpty() || silence) {
                plugin.getLogger().warning(plugin.messages().console("pack-no-mcpackhub", "count", files.size()));
            }
            return;
        }
        if (files.isEmpty() && !silence) {
            plugin.io().execute(() -> {
                try {
                    l.withdraw();
                } catch (LinkageError | RuntimeException ignored) {
                    // MCPackHub 已先停用
                }
            });
            return;
        }
        List<Key> mute = silence ? plugin.library().vanillaMusic() : List.of();
        String category = plugin.config().bedrockCategory();
        String javaDesc = Text.plain(plugin.messages().get("pack.java-description"));
        String bedrockDesc = Text.plain(plugin.messages().get("pack.bedrock-description"));
        plugin.io().execute(() -> {
            try {
                byte[] java = PackBuilder.java(files, mute, javaDesc);
                byte[] bedrock = files.isEmpty() ? null : PackBuilder.bedrock(files, category, bedrockDesc);
                l.submit(java, bedrock);
                plugin.getLogger().info(plugin.messages().console("pack-submitted", "count", files.size(),
                        "kb", (java.length + (bedrock == null ? 0 : bedrock.length)) / 1024));
            } catch (Exception e) {
                plugin.getLogger().warning(plugin.messages().console("pack-failed", "reason", String.valueOf(e.getMessage())));
            } catch (LinkageError ignored) {
                // MCPackHub 已先停用
            }
        });
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals("MCPackHub") && plugin.isEnabled() && link == null) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                connect();
                rebuild();
            });
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin().getName().equals("MCPackHub")) {
            link = null;
        }
    }
}
