package com.mervyn.beastwright;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.platform.Services;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record BWConfig(List<ResourceKey<Level>> wildMothDimensions) {

    private static final Codec<BWConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).listOf().fieldOf("wild_moth_dimensions").forGetter(BWConfig::wildMothDimensions)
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
                try (InputStream in = defaults()) {
                    Files.copy(in, file);
                }
            }
            try (Reader reader = Files.newBufferedReader(file)) {
                return parse(reader);
            }
        } catch (Exception e) {
            Constants.LOG.error("Can't read {}, using the defaults: {}", file, e.getMessage());
        }
        try (Reader reader = new InputStreamReader(defaults(), StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static BWConfig parse(Reader reader) {
        return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
    }

    private static InputStream defaults() {
        return BWConfig.class.getResourceAsStream("/" + FILE);
    }
}
