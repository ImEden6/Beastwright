package com.mervyn.beastwright;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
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

    @Test
    void firstStartWritesTheDefaults() {
        assertEquals(List.of(Level.OVERWORLD), BWConfig.load(folder).wildMothDimensions());
        assertTrue(Files.exists(folder.resolve("beastwright.json5")));
    }

    @Test
    void readsWhatTheOwnerWrote() throws IOException {
        Files.writeString(folder.resolve("beastwright.json5"), "{\n// mine\n\"wild_moth_dimensions\": [\"twilightforest:twilight_forest\"]}");
        assertEquals(List.of(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("twilightforest:twilight_forest"))), BWConfig.load(folder).wildMothDimensions());
    }

    @Test
    void missingSettingsKeepTheirDefaults() throws IOException {
        BWConfig fresh = BWConfig.load(folder.resolve("fresh"));
        Files.writeString(folder.resolve("beastwright.json5"), "{\"surface_lair_map_price\": 0}");
        assertEquals(new BWConfig(fresh.wildMothDimensions(), 0, fresh.undergroundLairMapPrice()), BWConfig.load(folder));
    }

    @Test
    void brokenFileKeepsTheDefaultsAndTheFile() throws IOException {
        Path file = Files.writeString(folder.resolve("beastwright.json5"), "{\"wild_moth_dimensions\": [");
        assertEquals(List.of(Level.OVERWORLD), BWConfig.load(folder).wildMothDimensions());
        assertEquals("{\"wild_moth_dimensions\": [", Files.readString(file));
    }
}
