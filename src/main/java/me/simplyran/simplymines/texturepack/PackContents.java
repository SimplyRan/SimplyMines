package me.simplyran.simplymines.texturepack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class PackContents {

    private static final String ASSETS = "assets/";
    private static final String META = "pack.mcmeta";
    public static final String HINT_KEY = "simplymines.canvas.pack-missing";
    private static final String HINT_LANG = "assets/simplymines/lang/en_us.json";

    private final Map<String, byte[]> files;

    private PackContents(Map<String, byte[]> files) {
        this.files = Collections.unmodifiableMap(files);
    }

    @NotNull
    public static PackContents read(byte @NotNull [] zip, boolean includeShaderOverlay) throws IOException {
        Map<String, byte[]> raw = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry; (entry = in.getNextEntry()) != null; ) {
                if (!entry.isDirectory()) raw.put(entry.getName().replace('\\', '/'), in.readAllBytes());
            }
        }

        Map<String, byte[]> files = new LinkedHashMap<>();
        raw.forEach((path, data) -> {
            if (path.startsWith(ASSETS) && isSafe(path)) files.put(path, data);
        });

        String overlay = includeShaderOverlay ? newestOverlay(raw.get(META)) : null;
        if (overlay != null) {
            String prefix = overlay + "/";
            raw.forEach((path, data) -> {
                if (path.startsWith(prefix + ASSETS) && isSafe(path)) files.put(path.substring(prefix.length()), data);
            });
        }
        files.put(HINT_LANG, ("{\"" + HINT_KEY + "\": \"\"}").getBytes(StandardCharsets.UTF_8));
        return new PackContents(files);
    }

    @NotNull
    public Map<String, byte[]> files() {
        return files;
    }

    public void writeTree(@NotNull Path root) throws IOException {
        for (Map.Entry<String, byte[]> file : files.entrySet()) {
            Path target = root.resolve(file.getKey()).normalize();
            if (!target.startsWith(root)) continue;
            Files.createDirectories(target.getParent());
            Files.write(target, file.getValue());
        }
    }

    private static boolean isSafe(String path) {
        return !path.contains("..") && !path.startsWith("/");
    }

    @Nullable
    private static String newestOverlay(byte @Nullable [] meta) {
        if (meta == null) return null;
        try {
            JsonObject root = JsonParser.parseString(new String(meta, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!root.has("overlays")) return null;
            String best = null;
            int bestFormat = Integer.MIN_VALUE;
            for (JsonElement element : root.getAsJsonObject("overlays").getAsJsonArray("entries")) {
                JsonObject entry = element.getAsJsonObject();
                int max = entry.has("max_format") ? entry.get("max_format").getAsInt() : Integer.MIN_VALUE;
                if (max > bestFormat && entry.has("directory")) {
                    bestFormat = max;
                    best = entry.get("directory").getAsString();
                }
            }
            return best;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
