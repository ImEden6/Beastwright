package com.mervyn.beastwright.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        int crates = 0;
        for (Path template : templates) {
            CompoundTag root;
            try (InputStream in = Files.newInputStream(template)) {
                root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            }
            for (Tag block : root.getListOrEmpty("blocks")) {
                CompoundTag nbt = ((CompoundTag) block).getCompoundOrEmpty("nbt");
                String id = nbt.getStringOr("id", "");
                if (!id.equals(PREFIX + "reward_vault") && !id.equals("minecraft:chest") && !id.equals("minecraft:barrel")) {
                    continue;
                }
                String table = nbt.getStringOr("LootTable", "");
                assertTrue(table.startsWith(PREFIX), template.getFileName() + " " + id + " has no loot table, got '" + table + "'");
                String path = "data/beastwright/loot_table/" + table.substring(PREFIX.length()) + ".json";
                assertNotNull(getClass().getClassLoader().getResource(path), template.getFileName() + " " + id + " loot table has no file: " + path);
                if (id.equals("minecraft:chest")) {
                    chests++;
                } else if (id.equals("minecraft:barrel")) {
                    crates++;
                } else {
                    vaults++;
                }
            }
        }
        assertFalse(vaults == 0, "found no reward vaults in the lair templates");
        assertFalse(chests == 0, "found no chests in the lair templates");
        assertFalse(crates == 0, "found no food crates in the lair templates");
    }

    @Test
    void everyFoodStandInHasAPaletteRule() throws IOException, URISyntaxException {
        Path data = Paths.get(getClass().getClassLoader().getResource("data/beastwright").toURI());
        Map<String, String> themes = new HashMap<>();
        try (Stream<Path> pools = Files.walk(data.resolve("worldgen/template_pool"))) {
            for (Path pool : pools.filter(p -> p.toString().endsWith(".json")).toList()) {
                for (JsonElement entry : json(pool).getAsJsonArray("elements")) {
                    JsonObject element = entry.getAsJsonObject().getAsJsonObject("element");
                    themes.put(path(element.get("location")), path(element.get("processors")).substring("lair/".length()));
                }
            }
        }
        try (Stream<Path> rooms = Files.list(data.resolve("structure/interior"))) {
            rooms.forEach(room -> themes.put("interior/" + room.getFileName().toString().replace(".nbt", ""), "pantry"));
        }
        int stocked = 0;
        for (var template : themes.entrySet()) {
            CompoundTag root;
            try (InputStream in = Files.newInputStream(data.resolve("structure/" + template.getKey() + ".nbt"))) {
                root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            }
            Set<String> rules = new HashSet<>();
            json(data.resolve("beastwright/palette/" + template.getValue() + "/default.json")).getAsJsonArray("rules")
                    .forEach(rule -> rules.add(rule.getAsJsonObject().get("from").getAsString()));
            for (Tag block : root.getListOrEmpty("palette")) {
                String name = ((CompoundTag) block).getStringOr("Name", "");
                if (name.equals("minecraft:observer") || name.equals("minecraft:target")) {
                    assertTrue(rules.contains(name), template.getKey() + " would keep its " + name + ", " + template.getValue() + " has no rule for it");
                    stocked++;
                }
            }
        }
        assertTrue(stocked > 0, "found no food stand-ins");
    }

    private static String path(JsonElement id) {
        return id.getAsString().substring(PREFIX.length());
    }

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
