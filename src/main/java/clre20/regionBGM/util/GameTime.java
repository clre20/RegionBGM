package clre20.regionBGM.util;

/**
 * 遊戲內時段：tick「開始-結束」（0～24000，0 = 早上 6 點、6000 = 正午、13000 = 入夜、18000 = 午夜），
 * 結束比開始小時代表跨過午夜（例如 13000-1000）。
 */
public record GameTime(int from, int to) {

    public static GameTime parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.replace(" ", "").replace('～', '-').replace('~', '-');
        int dash = t.indexOf('-');
        if (dash <= 0) {
            return null;
        }
        try {
            int a = Integer.parseInt(t.substring(0, dash));
            int b = Integer.parseInt(t.substring(dash + 1));
            if (a < 0 || b < 0 || a > 24000 || b > 24000 || a == b) {
                return null;
            }
            return new GameTime(a, b);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** @param dayTime 世界時間除以 24000 的餘數 */
    public boolean contains(long dayTime) {
        return from < to ? dayTime >= from && dayTime < to : dayTime >= from || dayTime < to;
    }

    @Override
    public String toString() {
        return from + "-" + to;
    }
}
