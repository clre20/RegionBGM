package clre20.regionBGM.model;

import clre20.regionBGM.util.Gap;
import net.kyori.adventure.sound.Sound;

import java.util.ArrayList;
import java.util.List;

/**
 * 一個區域：某個世界裡的長方體，或整個世界。只存世界名稱與座標，不持有 World。
 * 重疊時優先度大的優先；一樣大時範圍小的優先。
 */
public final class Region {

    public final String name;
    public String world;
    public boolean wholeWorld;
    public int minX, minY, minZ, maxX, maxY, maxZ;
    public int priority;
    /** 音量滑桿；null = 用 config 的預設。 */
    public Sound.Source category;
    /** 曲間空檔；null = 用 config 的預設。 */
    public Gap gap;
    public final List<Rule> rules = new ArrayList<>();
    /** 每次修改加一；播放中的玩家看到版本變了會重新套用規則。 */
    public int revision;

    public Region(String name) {
        this.name = name;
    }

    public void setCorners(int x1, int y1, int z1, int x2, int y2, int z2) {
        minX = Math.min(x1, x2);
        minY = Math.min(y1, y2);
        minZ = Math.min(z1, z2);
        maxX = Math.max(x1, x2);
        maxY = Math.max(y1, y2);
        maxZ = Math.max(z1, z2);
    }

    public boolean contains(String worldName, int x, int y, int z) {
        if (!world.equals(worldName)) {
            return false;
        }
        return wholeWorld || x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    /** 方塊數（整個世界為最大值），重疊時用來判斷誰的範圍比較小。 */
    public long volume() {
        if (wholeWorld) {
            return Long.MAX_VALUE;
        }
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    /** 第一條符合的規則的位置；都不符合時回傳 -1。 */
    public int match(long dayTime, java.time.LocalTime now) {
        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).matches(dayTime, now)) {
                return i;
            }
        }
        return -1;
    }

    public void changed() {
        revision++;
    }
}
