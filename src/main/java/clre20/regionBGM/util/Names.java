package clre20.regionBGM.util;

import java.io.File;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * 區域、播放清單的名稱：每段只能用文字、數字、_、-，可用 / 分子資料夾（最多 3 層），
 * 對應到 &lt;資料夾&gt;/&lt;名稱&gt;.yml，並確認實際路徑仍在該資料夾裡。
 */
public final class Names {

    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_-]{1,32}(/[\\p{L}\\p{N}_-]{1,32}){0,2}");
    private static final Pattern RESERVED = Pattern.compile("(?i)(con|prn|aux|nul|com[0-9]|lpt[0-9])");

    private Names() {
    }

    public static boolean valid(String name) {
        if (name == null || !NAME.matcher(name).matches()) {
            return false;
        }
        for (String part : name.split("/")) {
            if (RESERVED.matcher(part).matches()) {
                return false;
            }
        }
        return true;
    }

    /** 名稱對應的檔案；名稱不合法或跑出資料夾時回傳 null。 */
    public static File file(File folder, String name) {
        if (!valid(name)) {
            return null;
        }
        File file = new File(folder, name + ".yml");
        try {
            String root = folder.getCanonicalPath() + File.separator;
            return file.getCanonicalPath().startsWith(root) ? file : null;
        } catch (IOException e) {
            return null;
        }
    }
}
