package com.mervyn.beastwright;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BWConfigTest {

    @TempDir
    Path folder;

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void firstStartWritesTheDefaults() {
        assertEquals(List.of(Level.OVERWORLD), BWConfig.load(folder).wildMothDimensions());
        assertTrue(Files.exists(folder.resolve("beastwright.json5")));
    }

    @Test
    void readsWhatTheOwnerWrote() throws IOException {
        Files.writeString(folder.resolve("beastwright.json5"), "{\n// mine\n\"wild_moth_dimensions\": [\"twilightforest:twilight_forest\"]}");
        assertEquals(List.of(ResourceKey.create(Registries.DIMENSION, new ResourceLocation("twilightforest:twilight_forest"))), BWConfig.load(folder).wildMothDimensions());
    }

    @Test
    void missingSettingsKeepTheirDefaults() throws IOException {
        BWConfig fresh = BWConfig.load(folder.resolve("fresh"));
        Files.writeString(folder.resolve("beastwright.json5"), "{\"surface_lair_map_price\": 0}");
        assertEquals(new BWConfig(fresh.bossStrength(), fresh.healthPerExtraPlayer(), fresh.bosses(),
                fresh.tameAtHealth(), fresh.repairMinutes(), fresh.lairResetSeconds(), fresh.lairSpacing(), fresh.maxOfEachLair(), fresh.lairs(),
                fresh.wildMothDimensions(), fresh.wildMothNights(), 0, fresh.undergroundLairMapPrice(), fresh.tamedBossesTravel(), fresh.wanderDistance()), BWConfig.load(folder));
    }

    @Test
    void theExamplesInTheFileWork() throws IOException {
        Path file = folder.resolve("beastwright.json5");
        BWConfig.load(folder);
        String text = Files.readString(file)
                .replaceAll("// (\"beastwright:.*})", "$1")
                .replaceAll("\"(bosses|lairs)\": \\{},", "")
                .replaceFirst("(\"beastwright:victorian_dragon\".*)", "\"bosses\": {$1},")
                .replaceFirst("(\"beastwright:lair/opera_house\".*)", "\"lairs\": {$1},");
        Files.writeString(file, text);
        BWConfig config = BWConfig.load(folder);
        ResourceLocation opera = new ResourceLocation("beastwright:lair/opera_house");
        assertEquals(new BWConfig.Strength(1.5f, 0.8f, 2.0f), config.bosses().get(new ResourceLocation("beastwright:victorian_dragon")));
        assertEquals(1.5f, config.spacing(opera));
        assertEquals(3, config.most(opera));
        assertEquals(BWConfig.NO_LIMIT, config.most(new ResourceLocation("beastwright:lair/victorian_dragon")));
        assertEquals(2, config.lairs().get(opera).biomes().orElseThrow().size());
    }

    @Test
    void brokenFileKeepsTheDefaultsAndTheFile() throws IOException {
        Path file = Files.writeString(folder.resolve("beastwright.json5"), "{\"wild_moth_dimensions\": [");
        assertEquals(List.of(Level.OVERWORLD), BWConfig.load(folder).wildMothDimensions());
        assertEquals("{\"wild_moth_dimensions\": [", Files.readString(file));
    }
}
