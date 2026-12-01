package clre20.regionBGM.pack;

import clre20.regionBGM.music.TrackLibrary;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 產生 Java 版材質包（.zip）與基岩版材質包（.mcpack）。
 * 內容固定排序、時間戳固定，內容沒變時雜湊值也不會變，玩家不用重新下載。
 * 只在 I/O 執行緒呼叫。
 */
final class PackBuilder {

    private static final String NS = TrackLibrary.NS;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final long FIXED_TIME = 1_700_000_000_000L;
    private static final UUID BEDROCK_HEADER = UUID.nameUUIDFromBytes("regionbgm:bedrock:header".getBytes(StandardCharsets.UTF_8));
    private static final UUID BEDROCK_MODULE = UUID.nameUUIDFromBytes("regionbgm:bedrock:module".getBytes(StandardCharsets.UTF_8));

    private PackBuilder() {
    }

    // ------------------------------------------------------------------ Java

    static byte[] java(List<TrackLibrary.CustomFile> files, List<Key> silence, String description) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("pack.mcmeta", json(javaMeta(description)));
        if (!files.isEmpty()) {
            JsonObject sounds = new JsonObject();
            for (TrackLibrary.CustomFile f : files) {
                JsonObject s = new JsonObject();
                s.addProperty("name", NS + ":t/" + f.id());
                s.addProperty("stream", true);
                JsonArray list = new JsonArray();
                list.add(s);
                JsonObject event = new JsonObject();
                event.add("sounds", list);
                sounds.add("track." + f.id(), event);
            }
            entries.put("assets/" + NS + "/sounds.json", json(sounds));
            for (TrackLibrary.CustomFile f : files) {
                entries.put("assets/" + NS + "/sounds/t/" + f.id() + ".ogg", Files.readAllBytes(f.file().toPath()));
            }
        }
        if (!silence.isEmpty()) {
            // 原版背景音樂改成沒有任何聲音
            JsonObject vanilla = new JsonObject();
            for (Key k : silence) {
                JsonObject event = new JsonObject();
                event.addProperty("replace", true);
                event.add("sounds", new JsonArray());
                vanilla.add(k.value(), event);
            }
            entries.put("assets/minecraft/sounds.json", json(vanilla));
        }
        return zip(entries);
    }

    private static JsonObject javaMeta(String description) {
        JsonObject pack = new JsonObject();
        pack.addProperty("description", description);
        pack.addProperty("pack_format", 34);
        JsonObject supported = new JsonObject();
        supported.addProperty("min_inclusive", 34);
        supported.addProperty("max_inclusive", 9999);
        pack.add("supported_formats", supported);
        pack.addProperty("min_format", 34);
        pack.addProperty("max_format", 9999);
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        return root;
    }

    // --------------------------------------------------------------- Bedrock

    static byte[] bedrock(List<TrackLibrary.CustomFile> files, String category, String description) throws IOException {
        JsonObject defs = new JsonObject();
        for (TrackLibrary.CustomFile f : files) {
            JsonObject sound = new JsonObject();
            sound.addProperty("name", "sounds/" + NS + "/" + f.id());
            sound.addProperty("stream", true);
            sound.addProperty("load_on_low_memory", true);
            JsonArray list = new JsonArray();
            list.add(sound);
            JsonObject def = new JsonObject();
            def.addProperty("category", category);
            // 基岩版的音效固定在播放的位置；距離設大一點，玩家走動時音量不會明顯變小
            def.addProperty("min_distance", 512.0f);
            def.addProperty("max_distance", 1024.0f);
            def.add("sounds", list);
            // Geyser 會把 regionbgm:track.xxx 原樣轉給基岩版，另外加一個不含冒號的名稱備用
            defs.add(NS + ":track." + f.id(), def);
            defs.add(NS + ".track." + f.id(), def.deepCopy());
        }
        JsonObject soundDefs = new JsonObject();
        soundDefs.addProperty("format_version", "1.14.0");
        soundDefs.add("sound_definitions", defs);

        Map<String, byte[]> content = new LinkedHashMap<>();
        content.put("sounds/sound_definitions.json", json(soundDefs));
        for (TrackLibrary.CustomFile f : files) {
            content.put("sounds/" + NS + "/" + f.id() + ".ogg", Files.readAllBytes(f.file().toPath()));
        }
        // 版本號由內容決定：內容變了版本號就跟著變，基岩版玩家才會重新下載
        byte[] hash = digest(zip(content));
        int a = (hash[0] & 0x7F) << 8 | (hash[1] & 0xFF);
        int b = (hash[2] & 0x7F) << 8 | (hash[3] & 0xFF);

        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("manifest.json", json(manifest(a, b, description)));
        entries.putAll(content);
        return zip(entries);
    }

    private static JsonObject manifest(int a, int b, String description) {
        JsonArray version = new JsonArray();
        version.add(1);
        version.add(a);
        version.add(b);
        JsonArray engine = new JsonArray();
        engine.add(1);
        engine.add(20);
        engine.add(0);
        JsonObject header = new JsonObject();
        header.addProperty("name", "RegionBGM");
        header.addProperty("description", description);
        header.addProperty("uuid", BEDROCK_HEADER.toString());
        header.add("version", version);
        header.add("min_engine_version", engine);
        JsonObject module = new JsonObject();
        module.addProperty("type", "resources");
        module.addProperty("uuid", BEDROCK_MODULE.toString());
        module.add("version", version.deepCopy());
        JsonArray modules = new JsonArray();
        modules.add(module);
        JsonObject root = new JsonObject();
        root.addProperty("format_version", 2);
        root.add("header", header);
        root.add("modules", modules);
        return root;
    }

    // --------------------------------------------------------------- 工具

    private static byte[] json(Object o) {
        return GSON.toJson(o).getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                entry.setTime(FIXED_TIME);
                zip.putNextEntry(entry);
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static byte[] digest(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
