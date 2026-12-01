package clre20.regionBGM.bedrock;

import org.geysermc.floodgate.api.FloodgateApi;

import java.util.UUID;

/** Floodgate：只有伺服器有裝 Floodgate 時才會載入。 */
final class FloodgateHook {

    private FloodgateHook() {
    }

    static boolean isBedrock(UUID uuid) {
        return FloodgateApi.getInstance().isFloodgatePlayer(uuid);
    }
}
