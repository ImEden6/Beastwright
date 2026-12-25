package com.mervyn.beastwright;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mervyn.beastwright.platform.Services;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record BWConfig(List<ResourceKey<Level>> wildMothDimensions, int surfaceLairMapPrice, int undergroundLairMapPrice) {

    private static final Codec<BWConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).listOf().fieldOf("wild_moth_dimensions").forGetter(BWConfig::wildMothDimensions),
            Codec.intRange(0, Item.DEFAULT_MAX_STACK_SIZE).fieldOf("surface_lair_map_price").forGetter(BWConfig::surfaceLairMapPrice),
            Codec.intRange(0, Item.DEFAULT_MAX_STACK_SIZE).fieldOf("underground_lair_map_price").forGetter(BWConfig::undergroundLairMapPrice)
    ).apply(i, BWConfig::new));
    private static final String FILE = Constants.MOD_ID + ".json5";

    private static BWConfig current;

    public static void init() {
        current = load(Services.PLATFORM.configDir());
    }

    public static BWConfig get() {
        return current;
    }

    static BWConfig load(Path folder) {
        Path file = folder.resolve(FILE);
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(folder);
                try (InputStream in = defaultFile()) {
                    Files.copy(in, file);
                }
            }
            JsonObject settings = defaults();
            try (Reader reader = Files.newBufferedReader(file)) {
                settings.asMap().putAll(JsonParser.parseReader(reader).getAsJsonObject().asMap());
            }
            return parse(settings);
        } catch (Exception e) {
            Constants.LOG.error("Can't read {}, using the defaults: {}", file, e.getMessage());
        }
        return parse(defaults());
    }

    private static BWConfig parse(JsonObject settings) {
        return CODEC.parse(JsonOps.INSTANCE, settings).getOrThrow();
    }

    private static JsonObject defaults() {
        try (Reader reader = new InputStreamReader(defaultFile(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InputStream defaultFile() {
        return BWConfig.class.getResourceAsStream("/" + FILE);
    }
}
