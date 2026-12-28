package com.mervyn.beastwright.worldgen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairTemplateFacingTest {

    private static final Set<String> DIRECTIONS = Set.of("north", "south", "east", "west", "up", "down");

    @Test
    void everyPaletteFacingIsADirection() throws IOException, URISyntaxException {
        Path lairs = Paths.get(getClass().getClassLoader().getResource("data/beastwright/structure/lair").toURI());
        List<Path> templates;
        try (Stream<Path> walk = Files.walk(lairs)) {
            templates = walk.filter(p -> p.toString().endsWith(".nbt")).toList();
        }
        int facings = 0;
        for (Path template : templates) {
            CompoundTag root;
            try (InputStream in = Files.newInputStream(template)) {
                root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            }
            for (Tag entry : root.getListOrEmpty("palette")) {
                CompoundTag state = (CompoundTag) entry;
                CompoundTag properties = state.getCompoundOrEmpty("Properties");
                if (!properties.contains("facing")) {
                    continue;
                }
                String facing = properties.getStringOr("facing", "");
                assertTrue(DIRECTIONS.contains(facing), template.getFileName() + " has " + state.getStringOr("Name", "") + " with facing=" + facing);
                facings++;
            }
        }
        assertFalse(facings == 0, "found no facing properties in the lair templates");
    }
}
