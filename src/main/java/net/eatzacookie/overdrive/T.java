package net.eatzacookie.overdrive;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Lightweight translations. Every label is looked up by its English text; if the current game language has an entry it is
 * used, otherwise the English text shows. Language files are JSON objects {"English text": "translation"}:
 *   bundled:  assets/overdrive/lang/<code>.json         (e.g. es_es.json)
 *   yours:    config/overdrive/lang/<code>.json         (overrides bundled; no rebuild needed)
 * Start the game with -Doverdrive.dumpLang=true and visit pages to write config/overdrive/lang_template.json
 * listing every label seen, as a starting point for a new translation.
 */
public final class T {
    private static Map<String, String> map = new HashMap<>();
    private static String loaded = "";
    private static boolean forced;
    private static final Map<String, String> seen = Boolean.getBoolean("overdrive.dumpLang") ? new TreeMap<>() : null;

    private T() {}

    public static String tr(String english) {
        if (english == null || english.isEmpty()) return english;
        ensure();
        if (seen != null) seen.put(english, english);
        String v = map.get(english);
        return v != null ? v : english;
    }

    private static void ensure() {
        if (forced) return;
        String code = "en_us";
        try { code = Minecraft.getInstance().getLanguageManager().getSelected(); } catch (RuntimeException | NoClassDefFoundError ignored) { }
        if (code == null) code = "en_us";
        if (code.equals(loaded)) return;
        loaded = code;
        Map<String, String> m = new HashMap<>();
        try (InputStream in = T.class.getResourceAsStream("/assets/overdrive/lang/" + code + ".json")) {
            if (in != null) read(new String(in.readAllBytes(), StandardCharsets.UTF_8), m);
        } catch (Exception ignored) { }
        try {
            Path user = Config.dir().resolve("lang").resolve(code + ".json");
            if (Files.exists(user)) read(Files.readString(user, StandardCharsets.UTF_8), m);
        } catch (Exception ignored) { }
        map = m;
    }

    static void read(String json, Map<String, String> into) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        for (var e : o.entrySet()) { JsonElement v = e.getValue(); if (v != null && !v.isJsonNull()) into.put(e.getKey(), v.getAsString()); }
    }

    /** Test hook. */
    static void setMap(Map<String, String> m) { map = m; forced = true; }

    public static void dump() {
        if (seen == null || seen.isEmpty()) return;
        try {
            Files.createDirectories(Config.dir());
            StringBuilder b = new StringBuilder("{\n");
            int i = 0;
            for (String k : seen.keySet()) { b.append("  \"").append(k.replace("\\", "\\\\").replace("\"", "\\\"")).append("\": \"\"").append(++i < seen.size() ? ",\n" : "\n"); }
            Files.writeString(Config.dir().resolve("lang_template.json"), b.append("}\n").toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) { }
    }
}
