package com.mervyn.beastwright.client;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.ExtraCodecs;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BossScale {

    static final String FILE = "beastwright.boss_scales.json";
    private static final Codec<Map<String, Float>> BY_BOSS = Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_FLOAT.fieldOf("scale").codec());
    static final Map<String, Float> SCALES = load();

    public static float of(String boss) {
        return SCALES.get(boss);
    }

    private static Map<String, Float> load() {
        try (Reader reader = new InputStreamReader(BossScale.class.getResourceAsStream("/" + FILE), StandardCharsets.UTF_8)) {
            return BY_BOSS.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(false, error -> {});
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
