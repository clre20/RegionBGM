package clre20.regionBGM.bedrock;

import org.bukkit.Bukkit;

import java.util.UUID;

/**
 * 判斷玩家是不是基岩版（Floodgate 優先，其次 Geyser）。兩個都沒裝時一律視為 Java 版。
 * 相關類別只在對應插件啟用時才載入。
 */
public final class Bedrock {

    private Bedrock() {
    }

    public static boolean is(UUID uuid) {
        try {
            if (Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
                return FloodgateHook.isBedrock(uuid);
            }
            if (Bukkit.getPluginManager().isPluginEnabled("Geyser-Spigot")) {
                return GeyserHook.isBedrock(uuid);
            }
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
        return false;
    }
}
