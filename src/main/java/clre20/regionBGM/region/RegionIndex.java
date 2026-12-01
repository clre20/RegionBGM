package clre20.regionBGM.region;

import clre20.regionBGM.model.Region;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 依世界與區塊建立的區域索引：查詢時只檢查玩家所在區塊有關的區域，不用掃全部。
 * 很大的區域（超過 4096 個區塊）與整個世界的區域不放進區塊索引，改成每次直接檢查。
 * 只在主執行緒使用；區域有新增、刪除或改範圍時呼叫 {@link #rebuild}。
 */
public final class RegionIndex {

    private static final int MAX_INDEXED_CHUNKS = 4096;

    /** 優先度大的在前；一樣大時範圍小的在前。 */
    public static final Comparator<Region> ORDER = Comparator.comparingInt((Region r) -> -r.priority)
            .thenComparingLong(Region::volume)
            .thenComparing(r -> r.name);

    private static final class WorldIndex {
        final Map<Long, List<Region>> chunks = new HashMap<>();
        final List<Region> large = new ArrayList<>();
    }

    private Map<String, WorldIndex> worlds = new HashMap<>();

    public void rebuild(Collection<Region> regions) {
        Map<String, WorldIndex> out = new HashMap<>();
        for (Region r : regions) {
            WorldIndex w = out.computeIfAbsent(r.world, k -> new WorldIndex());
            if (r.wholeWorld) {
                w.large.add(r);
                continue;
            }
            int cx1 = r.minX >> 4, cx2 = r.maxX >> 4, cz1 = r.minZ >> 4, cz2 = r.maxZ >> 4;
            long count = (long) (cx2 - cx1 + 1) * (cz2 - cz1 + 1);
            if (count > MAX_INDEXED_CHUNKS) {
                w.large.add(r);
                continue;
            }
            for (int cx = cx1; cx <= cx2; cx++) {
                for (int cz = cz1; cz <= cz2; cz++) {
                    w.chunks.computeIfAbsent(key(cx, cz), k -> new ArrayList<>(2)).add(r);
                }
            }
        }
        for (WorldIndex w : out.values()) {
            w.large.sort(ORDER);
            for (List<Region> l : w.chunks.values()) {
                l.sort(ORDER);
            }
        }
        worlds = out;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    /** 這個位置生效的區域（優先度最高、範圍最小的）；沒有時回傳 null。 */
    public Region find(String world, int x, int y, int z) {
        WorldIndex w = worlds.get(world);
        if (w == null) {
            return null;
        }
        Region best = null;
        List<Region> list = w.chunks.get(key(x >> 4, z >> 4));
        if (list != null) {
            for (Region r : list) {
                if (r.contains(world, x, y, z)) {
                    best = r;
                    break;
                }
            }
        }
        for (Region r : w.large) {
            if (best != null && ORDER.compare(r, best) >= 0) {
                break;
            }
            if (r.contains(world, x, y, z)) {
                best = r;
                break;
            }
        }
        return best;
    }
}
