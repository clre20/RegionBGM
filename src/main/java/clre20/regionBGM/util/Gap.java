package clre20.regionBGM.util;

import java.util.concurrent.ThreadLocalRandom;

/** 曲間空檔：「最少-最多」秒，每次隨機；也可以只寫一個數字。 */
public record Gap(int min, int max) {

    public static final int LIMIT = 86_400;

    /** 格式錯誤時回傳 null。 */
    public static Gap parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.replace(" ", "").replace('～', '-').replace('~', '-');
        try {
            int dash = t.indexOf('-');
            int a = Integer.parseInt(dash < 0 ? t : t.substring(0, dash));
            int b = dash < 0 ? a : Integer.parseInt(t.substring(dash + 1));
            if (a < 0 || b < 0 || a > LIMIT || b > LIMIT) {
                return null;
            }
            return new Gap(Math.min(a, b), Math.max(a, b));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public long randomMillis() {
        int s = min == max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
        return s * 1000L;
    }

    @Override
    public String toString() {
        return min == max ? String.valueOf(min) : min + "-" + max;
    }
}
