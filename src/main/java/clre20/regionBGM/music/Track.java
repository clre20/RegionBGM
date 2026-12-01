package clre20.regionBGM.music;

import net.kyori.adventure.key.Key;

/**
 * 一首可以播放的曲目。
 *
 * @param ref     播放清單裡的寫法（不含 |秒數）
 * @param sound   實際播放的音效
 * @param seconds 長度
 * @param custom  是否為 sounds/ 裡的自訂音樂（玩家要先載入材質包）
 */
public record Track(String ref, Key sound, double seconds, boolean custom) {

    public long millis() {
        return Math.max(1000L, Math.round(seconds * 1000));
    }
}
