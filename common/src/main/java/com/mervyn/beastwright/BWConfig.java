package com.mervyn.beastwright;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mervyn.beastwright.platform.Services;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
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
import java.util.Map;
import java.util.Optional;

public record BWConfig(Strength bossStrength, float healthPerExtraPlayer, Map<ResourceLocation, Strength> bosses, float tameAtHealth, int repairMinutes,
                       int lairResetSeconds, float lairSpacing, int maxOfEachLair, Map<ResourceLocation, Lair> lairs, List<ResourceKey<Level>> wildMothDimensions, int wildMothNights,
                       int surfaceLairMapPrice, int undergroundLairMapPrice, boolean tamedBossesTravel, int wanderDistance) {

    public static final int NO_LIMIT = -1;
    private static final Codec<Float> HEALTH = Codec.floatRange(0.1f, 100.0f);
    private static final Codec<Float> TIMES = Codec.floatRange(0.0f, 100.0f);
    private static final Codec<Float> SPACING = Codec.floatRange(0.25f, 20.0f);
    private static final Codec<Integer> MOST = Codec.intRange(NO_LIMIT, Integer.MAX_VALUE);

    public record Strength(float health, float damage, float armour) {

        private static final Strength NORMAL = new Strength(1.0f, 1.0f, 1.0f);
        private static final MapCodec<Strength> ALL = RecordCodecBuilder.mapCodec(i -> i.group(
                HEALTH.fieldOf("boss_health").forGetter(Strength::health),
                TIMES.fieldOf("boss_damage").forGetter(Strength::damage),
                TIMES.fieldOf("boss_armour").forGetter(Strength::armour)
        ).apply(i, Strength::new));
        private static final Codec<Strength> ONE = RecordCodecBuilder.create(i -> i.group(
                strictOptional("health", HEALTH, 1.0f).forGetter(Strength::health),
                strictOptional("damage", TIMES, 1.0f).forGetter(Strength::damage),
                strictOptional("armour", TIMES, 1.0f).forGetter(Strength::armour)
        ).apply(i, Strength::new));
    }

    public record Lair(float spacing, Optional<Integer> max, Optional<List<ExtraCodecs.TagOrElementLocation>> biomes) {

        private static final Lair NORMAL = new Lair(1.0f, Optional.empty(), Optional.empty());
        private static final Codec<Lair> CODEC = RecordCodecBuilder.create(i -> i.group(
                strictOptional("spacing", SPACING, 1.0f).forGetter(Lair::spacing),
                strictOptional("max", MOST).forGetter(Lair::max),
                strictOptional("biomes", ExtraCodecs.TAG_OR_ELEMENT_ID.listOf()).forGetter(Lair::biomes)
        ).apply(i, Lair::new));
    }

    private static final Codec<BWConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Strength.ALL.forGetter(BWConfig::bossStrength),
            Codec.floatRange(0.0f, 10.0f).fieldOf("boss_health_per_extra_player").forGetter(BWConfig::healthPerExtraPlayer),
            Codec.unboundedMap(ResourceLocation.CODEC, Strength.ONE).fieldOf("bosses").forGetter(BWConfig::bosses),
            Codec.floatRange(0.0f, 1.0f).fieldOf("tame_at_health").forGetter(BWConfig::tameAtHealth),
            Codec.intRange(0, 1440).fieldOf("repair_minutes").forGetter(BWConfig::repairMinutes),
            Codec.intRange(1, 3600).fieldOf("lair_reset_seconds").forGetter(BWConfig::lairResetSeconds),
            SPACING.fieldOf("lair_spacing").forGetter(BWConfig::lairSpacing),
            MOST.fieldOf("max_of_each_lair").forGetter(BWConfig::maxOfEachLair),
            Codec.unboundedMap(ResourceLocation.CODEC, Lair.CODEC).fieldOf("lairs").forGetter(BWConfig::lairs),
            ResourceKey.codec(Registries.DIMENSION).listOf().fieldOf("wild_moth_dimensions").forGetter(BWConfig::wildMothDimensions),
            Codec.intRange(1, 1000).fieldOf("wild_moth_nights").forGetter(BWConfig::wildMothNights),
            Codec.intRange(0, Item.MAX_STACK_SIZE).fieldOf("surface_lair_map_price").forGetter(BWConfig::surfaceLairMapPrice),
            Codec.intRange(0, Item.MAX_STACK_SIZE).fieldOf("underground_lair_map_price").forGetter(BWConfig::undergroundLairMapPrice),
            Codec.BOOL.fieldOf("tamed_bosses_travel").forGetter(BWConfig::tamedBossesTravel),
            Codec.intRange(16, 1024).fieldOf("wander_distance").forGetter(BWConfig::wanderDistance)
    ).apply(i, BWConfig::new));
    private static final String FILE = Constants.MOD_ID + ".json5";

    private static BWConfig current;

    private static <T> MapCodec<Optional<T>> strictOptional(String name, Codec<T> codec) {
        return ExtraCodecs.JSON.optionalFieldOf(name).flatXmap(
                json -> json.map(j -> codec.parse(JsonOps.INSTANCE, j).map(Optional::of)).orElseGet(() -> DataResult.success(Optional.empty())),
                value -> value.map(v -> codec.encodeStart(JsonOps.INSTANCE, v).map(Optional::of)).orElseGet(() -> DataResult.success(Optional.empty())));
    }

    private static <T> MapCodec<T> strictOptional(String name, Codec<T> codec, T otherwise) {
        return strictOptional(name, codec).xmap(value -> value.orElse(otherwise), Optional::of);
    }

    public static void init() {
        current = load(Services.PLATFORM.configDir());
    }

    public static BWConfig get() {
        return current;
    }

    public static void use(BWConfig config) {
        current = config;
    }

    public Strength strength(EntityType<?> boss) {
        Strength own = bosses.getOrDefault(EntityType.getKey(boss), Strength.NORMAL);
        return new Strength(bossStrength.health * own.health, bossStrength.damage * own.damage, bossStrength.armour * own.armour);
    }

    public float spacing(ResourceLocation lair) {
        return lairSpacing * lairs.getOrDefault(lair, Lair.NORMAL).spacing;
    }

    public int most(ResourceLocation lair) {
        return lairs.getOrDefault(lair, Lair.NORMAL).max.orElse(maxOfEachLair);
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
        return CODEC.parse(JsonOps.INSTANCE, settings).getOrThrow(false, error -> {});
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
