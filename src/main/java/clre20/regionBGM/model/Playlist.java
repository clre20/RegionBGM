package clre20.regionBGM.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 播放清單：曲目（音樂庫的編號）與播放模式。 */
public final class Playlist {

    /** order = 依序輪播；shuffle = 每輪打亂順序、每首播一次；random = 每首都隨機挑（可能重複）。 */
    public enum Mode {
        ORDER, SHUFFLE, RANDOM;

        public static Mode parse(String s) {
            try {
                return valueOf(s == null ? "ORDER" : s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return ORDER;
            }
        }

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final String name;
    public Mode mode = Mode.ORDER;
    public final List<String> tracks = new ArrayList<>();

    public Playlist(String name) {
        this.name = name;
    }
}
