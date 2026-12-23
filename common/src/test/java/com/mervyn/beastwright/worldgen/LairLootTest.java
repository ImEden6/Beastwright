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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairLootTest {

    private static final String PREFIX = "beastwright:";

    @Test
    void everyVaultAndChestHasLoot() throws IOException, URISyntaxException {
        Path lairs = Paths.get(getClass().getClassLoader().getResource("data/beastwright/structure/lair").toURI());
        List<Path> templates;
        try (Stream<Path> walk = Files.walk(lairs)) {
            templates = walk.filter(p -> p.toString().endsWith(".nbt")).toList();
        }
        int vaults = 0;
        int chests = 0;
        for (Path template : templates) {
            CompoundTag root;
            try (InputStream in = Files.newInputStream(template)) {
                root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            }
            for (Tag block : root.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag nbt = ((CompoundTag) block).getCompound("nbt");
                String id = nbt.getString("id");
                if (!id.equals(PREFIX + "reward_vault") && !id.equals("minecraft:chest")) {
                    continue;
                }
                String table = nbt.getString("LootTable");
                assertTrue(table.startsWith(PREFIX), template.getFileName() + " " + id + " has no loot table, got '" + table + "'");
                String path = "data/beastwright/loot_table/" + table.substring(PREFIX.length()) + ".json";
                assertNotNull(getClass().getClassLoader().getResource(path), template.getFileName() + " " + id + " loot table has no file: " + path);
                if (id.equals("minecraft:chest")) {
                    chests++;
                } else {
                    vaults++;
                }
            }
        }
        assertFalse(vaults == 0, "found no reward vaults in the lair templates");
        assertFalse(chests == 0, "found no chests in the lair templates");
    }
}
