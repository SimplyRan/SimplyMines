package me.simplyran.simplymines.blocks;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class IconResolver implements AutoCloseable {

    private static final List<String> TEXTURE_KEYS = List.of("all", "side", "front", "north", "layer0", "particle", "top", "end");
    private static final int MAX_PARENTS = 4;

    private final boolean sprites;
    private final Map<BlockSource, File> packs;
    private final Map<BlockSource, ZipFile> opened = new EnumMap<>(BlockSource.class);
    private final Map<String, JsonObject> jsonCache = new HashMap<>();

    public IconResolver(boolean sprites, @NotNull Map<BlockSource, File> packs) {
        this.sprites = sprites;
        this.packs = packs;
    }

    @Nullable
    public BlockIcon vanilla(@NotNull Material material) {
        if (!sprites) return null;
        String texture = VanillaTextures.texture(material);
        return texture == null ? null : new BlockIcon(BlockIcon.BLOCKS_ATLAS, "minecraft:block/" + texture);
    }

    @Nullable
    public BlockIcon custom(@NotNull String id, @NotNull BlockSource source, @Nullable NamespacedKey itemModel) {
        if (!sprites || itemModel == null) return null;
        ZipFile zip = zip(source);
        if (zip == null) return null;
        JsonObject definition = json(zip, source, path(itemModel.getNamespace(), "items", itemModel.getKey()));
        String model = definition == null ? itemModel.toString() : firstModel(definition);
        return model == null ? null : texture(zip, source, model);
    }

    @Nullable
    private BlockIcon texture(ZipFile zip, BlockSource source, String modelRef) {
        String current = modelRef;
        for (int depth = 0; depth <= MAX_PARENTS && current != null; depth++) {
            String[] key = split(current);
            JsonObject model = json(zip, source, path(key[0], "models", key[1]));
            if (model == null) return null;
            if (model.get("textures") instanceof JsonObject textures) {
                String texture = pickTexture(textures);
                if (texture != null) return atlasIcon(texture);
            }
            current = model.get("parent") instanceof JsonElement parent && parent.isJsonPrimitive() ? parent.getAsString() : null;
        }
        return null;
    }

    @Nullable
    private static BlockIcon atlasIcon(String texture) {
        String[] key = split(texture);
        if (!key[1].startsWith("block/") && !key[1].startsWith("item/")) return null;
        return BlockIcon.forTexture(key[0] + ":" + key[1]);
    }

    @Nullable
    private static String pickTexture(JsonObject textures) {
        for (String name : TEXTURE_KEYS) {
            String value = resolveReference(textures, name);
            if (value != null) return value;
        }
        for (String name : textures.keySet()) {
            String value = resolveReference(textures, name);
            if (value != null) return value;
        }
        return null;
    }

    @Nullable
    private static String resolveReference(JsonObject textures, String name) {
        String value = name;
        for (int hops = 0; hops < 8; hops++) {
            JsonElement element = textures.get(value);
            if (element == null || !element.isJsonPrimitive()) return null;
            value = element.getAsString();
            if (!value.startsWith("#")) return value;
            value = value.substring(1);
        }
        return null;
    }

    @Nullable
    private static String firstModel(JsonElement element) {
        if (element instanceof JsonObject object) {
            if (object.get("model") instanceof JsonElement model && model.isJsonPrimitive()) return model.getAsString();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                String found = firstModel(entry.getValue());
                if (found != null) return found;
            }
        } else if (element != null && element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                String found = firstModel(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Nullable
    private JsonObject json(ZipFile zip, BlockSource source, String path) {
        String cacheKey = source.name() + '|' + path;
        if (jsonCache.containsKey(cacheKey)) return jsonCache.get(cacheKey);
        JsonObject parsed = null;
        ZipEntry entry = zip.getEntry(path);
        if (entry != null) {
            try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                if (JsonParser.parseReader(reader) instanceof JsonObject object) parsed = object;
            } catch (IOException | RuntimeException ignored) {
            }
        }
        jsonCache.put(cacheKey, parsed);
        return parsed;
    }

    @Nullable
    private ZipFile zip(BlockSource source) {
        if (opened.containsKey(source)) return opened.get(source);
        File file = packs.get(source);
        ZipFile zip = null;
        if (file != null && file.isFile()) {
            try {
                zip = new ZipFile(file);
            } catch (IOException ignored) {
            }
        }
        opened.put(source, zip);
        return zip;
    }

    private static String path(String namespace, String folder, String key) {
        return "assets/" + namespace + "/" + folder + "/" + key + ".json";
    }

    private static String[] split(String reference) {
        int colon = reference.indexOf(':');
        return colon < 0 ? new String[]{"minecraft", reference} : new String[]{reference.substring(0, colon), reference.substring(colon + 1)};
    }

    @Override
    public void close() {
        for (ZipFile zip : opened.values()) {
            if (zip == null) continue;
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
        opened.clear();
        jsonCache.clear();
    }
}
