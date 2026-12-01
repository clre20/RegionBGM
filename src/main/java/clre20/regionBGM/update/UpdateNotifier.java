package clre20.regionBGM.update;

import clre20.regionBGM.RegionBGM;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

/** 版本檢查結果的顯示，以及有新版時管理員登入 3 秒後的提醒。 */
public final class UpdateNotifier implements Listener {

    public static final String PERMISSION = "regionbgm.version";

    private final RegionBGM plugin;

    public UpdateNotifier(RegionBGM plugin) {
        this.plugin = plugin;
    }

    /** 啟動時：有 HttpHub 時交給它統一檢查與提醒，否則自己在背景檢查一次。 */
    public void startup() {
        if (!plugin.config().updateCheckOnStartup()) {
            return;
        }
        if (hubEnabled()) {
            try {
                clre20.httpHub.api.HttpHubAPI.registerUpdateCheck(plugin, UpdateChecker.REPO,
                        plugin.getPluginMeta().getVersion(), PERMISSION, null);
                return;
            } catch (LinkageError | RuntimeException ignored) {
                // HttpHub 版本不合：改由自己檢查
            }
        }
        plugin.updates().check().thenAccept(r -> runSync(() -> {
            switch (r.status()) {
                case NEWER -> plugin.getLogger().warning(plugin.messages().console("update-newer",
                        "latest", r.latest(), "current", r.current(), "url", UpdateChecker.PAGE));
                case LATEST -> plugin.getLogger().info(plugin.messages().console("update-latest"));
                case DEV -> plugin.getLogger().info(plugin.messages().console("update-dev"));
                case FAILED -> plugin.getLogger().info(plugin.messages().console("update-failed",
                        "reason", plugin.messages().get(r.reasonKey())));
            }
        }));
    }

    private static boolean hubEnabled() {
        return Bukkit.getPluginManager().isPluginEnabled("HttpHub");
    }

    /** /bgm version。 */
    public void showTo(CommandSender sender) {
        plugin.messages().send(sender, "version.current", "version", plugin.getPluginMeta().getVersion());
        plugin.messages().send(sender, "version.checking");
        plugin.updates().check().thenAccept(r -> runSync(() -> {
            switch (r.status()) {
                case NEWER -> plugin.messages().send(sender, "version.newer",
                        "latest", r.latest(), "current", r.current(), "url", UpdateChecker.PAGE);
                case LATEST -> plugin.messages().send(sender, "version.latest");
                case DEV -> plugin.messages().send(sender, "version.dev");
                case FAILED -> plugin.messages().send(sender, "version.failed", "reason", plugin.messages().get(r.reasonKey()));
            }
        }));
    }

    private void runSync(Runnable r) {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, r);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // 有 HttpHub 時由它統一提醒，避免重複；關閉檢查更新時也不提醒
        if (!plugin.config().updateNotifyOnJoin() || !plugin.config().updateCheckOnStartup()
                || !player.hasPermission(PERMISSION) || hubEnabled()) {
            return;
        }
        UUID id = player.getUniqueId();
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.updates().check().thenAccept(r -> {
            if (r.status() != UpdateChecker.Status.NEWER) {
                return;
            }
            runSync(() -> {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    plugin.messages().send(p, "version.join-notify",
                            "latest", r.latest(), "current", r.current(), "url", UpdateChecker.PAGE);
                }
            });
        }), 60L);
    }
}
