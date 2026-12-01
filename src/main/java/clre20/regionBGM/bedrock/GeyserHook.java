package clre20.regionBGM.bedrock;

import org.geysermc.geyser.api.GeyserApi;

import java.util.UUID;

/** Geyser：只有伺服器有裝 Geyser 時才會載入。 */
final class GeyserHook {

    private GeyserHook() {
    }

    static boolean isBedrock(UUID uuid) {
        return GeyserApi.api().isBedrockPlayer(uuid);
    }
}
