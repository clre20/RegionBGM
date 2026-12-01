package clre20.regionBGM.update;

import java.util.concurrent.CompletableFuture;

/**
 * 從 GitHub Releases 檢查新版本（標籤 v1.0.0 這種格式，比對時去掉 v）。
 * 結果快取 10 分鐘、不定時輪詢；查詢時才用一條虛擬執行緒。
 */
public final class UpdateChecker {

    public static final String REPO = "clre20/RegionBGM";
    public static final String PAGE = "https://github.com/" + REPO + "/releases";
    private static final long CACHE_MILLIS = 10 * 60 * 1000L;

    public enum Status { NEWER, LATEST, DEV, FAILED }

    /** 檢查結果。FAILED 時 reasonKey 是 messages.yml 的 version.reason-* 鍵。 */
    public record Result(Status status, String current, String latest, String reasonKey) {
    }

    private final String current;
    private CompletableFuture<Result> cached;
    private long cachedAt;

    public UpdateChecker(String current) {
        this.current = current;
    }

    /** 取得檢查結果（10 分鐘內重複呼叫直接用快取）。 */
    public synchronized CompletableFuture<Result> check() {
        long now = System.currentTimeMillis();
        if (cached != null && (!cached.isDone() || now - cachedAt < CACHE_MILLIS)) {
            return cached;
        }
        cachedAt = now;
        cached = UpdateLookup.latest(REPO, "RegionBGM/" + current).handle((latest, err) -> {
            if (err != null) {
                return new Result(Status.FAILED, current, null, "version.reason-offline");
            }
            if (latest == null) {
                return new Result(Status.FAILED, current, null, "version.reason-no-release");
            }
            int cmp = UpdateLookup.compare(latest, current);
            Status status = cmp > 0 ? Status.NEWER : cmp < 0 ? Status.DEV : Status.LATEST;
            return new Result(status, current, latest, null);
        });
        return cached;
    }
}
