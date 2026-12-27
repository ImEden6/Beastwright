package com.mervyn.beastwright;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataReferencesTest {

    private static final Map<String, Set<String>> KNOWN = new HashMap<>();
    private static Path data;
    private static Path ours;

    private final Set<String> missing = new TreeSet<>();

    @BeforeAll
    static void listEverythingThatExists() throws IOException, URISyntaxException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ours = Paths.get(DataReferencesTest.class.getClassLoader().getResource("data/beastwright").toURI());
        data = ours.getParent();
        BuiltInRegistries.BLOCK.keySet().forEach(id -> know("block", id.toString()));
        BuiltInRegistries.ITEM.keySet().forEach(id -> know("item", id.toString()));
        BuiltInRegistries.BLOCK_ENTITY_TYPE.keySet().forEach(id -> know("block entity", id.toString()));
        BuiltInRegistries.ENTITY_TYPE.keySet().forEach(id -> know("entity type", id.toString()));
        BuiltInRegistries.FLUID.keySet().forEach(id -> know("fluid", id.toString()));
        for (String key : json(ours.resolve("../../assets/beastwright/lang/en_us.json")).keySet()) {
            String[] parts = key.split("\\.");
            if (parts.length != 3 || !parts[1].equals("beastwright")) {
                continue;
            }
            String id = "beastwright:" + parts[2];
            switch (parts[0]) {
                case "block" -> {
                    know("block", id);
                    know("block entity", id);
                    know("item", id);
                }
                case "item" -> know("item", id);
                case "entity" -> know("entity type", id);
                default -> {
                }
            }
        }
        HolderLookup.Provider vanilla = VanillaRegistries.createLookup();
        vanilla.lookupOrThrow(Registries.BIOME).listElementIds().forEach(key -> know("biome", key.location().toString()));
        vanilla.lookupOrThrow(Registries.STRUCTURE).listElementIds().forEach(key -> know("structure", key.location().toString()));
        vanilla.lookupOrThrow(Registries.STRUCTURE_SET).listElementIds().forEach(key -> know("structure set", key.location().toString()));
        vanilla.lookupOrThrow(Registries.TEMPLATE_POOL).listElementIds().forEach(key -> know("template pool", key.location().toString()));
        knowFiles("structure", "worldgen/structure", ".json");
        knowFiles("structure set", "worldgen/structure_set", ".json");
        knowFiles("template pool", "worldgen/template_pool", ".json");
        knowFiles("processor list", "worldgen/processor_list", ".json");
        knowFiles("dimension type", "dimension_type", ".json");
        knowFiles("loot table", "loot_tables", ".json");
        knowFiles("template", "structures", ".nbt");
    }

    @Test
    void paletteBlocksExist() throws IOException {
        for (Path file : files(ours.resolve("beastwright/palette"), ".json")) {
            JsonObject palette = json(file);
            for (JsonElement rule : palette.getAsJsonArray("rules")) {
                check("block", rule.getAsJsonObject().get("from"), file);
                if (palette.has("required_mods")) {
                    continue;
                }
                for (JsonElement target : rule.getAsJsonObject().getAsJsonArray("to")) {
                    if (target.getAsJsonObject().has("tag")) {
                        checkTag("blocks", target.getAsJsonObject().get("tag").getAsString(), file);
                    } else {
                        check("block", target.getAsJsonObject().get("block"), file);
                    }
                }
            }
        }
        nothingMissing();
    }

    @Test
    void templateBlocksAndTheirDataExist() throws IOException {
        Map<String, Set<String>> modsNeeded = modsNeededByTemplates();
        int version = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        for (Path file : files(ours.resolve("structures"), ".nbt")) {
            CompoundTag root;
            try (InputStream in = Files.newInputStream(file)) {
                root = NbtIo.readCompressed(in);
            }
            assertEquals(version, root.getInt("DataVersion"), file.toString());
            Set<String> mods = modsNeeded.getOrDefault(id(ours.resolve("structures"), file, ".nbt"), Set.of());
            for (Tag entry : root.getList("palette", Tag.TAG_COMPOUND)) {
                CompoundTag state = (CompoundTag) entry;
                String name = state.getString("Name");
                if (!mods.contains(new ResourceLocation(name).getNamespace())) {
                    check("block", name, file);
                    checkProperties(name, state.getCompound("Properties"), file);
                }
            }
            for (Tag entry : root.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag nbt = ((CompoundTag) entry).getCompound("nbt");
                if (nbt.contains("id") && !mods.contains(new ResourceLocation(nbt.getString("id")).getNamespace())) {
                    check("block entity", nbt.getString("id"), file);
                }
                if (nbt.contains("LootTable")) {
                    check("loot table", nbt.getString("LootTable"), file);
                }
                if (nbt.getString("id").equals("minecraft:jigsaw")) {
                    check("template pool", nbt.getString("pool"), file);
                    check("block", nbt.getString("final_state"), file);
                }
                for (Tag boss : nbt.getCompound("lair").getList("bosses", Tag.TAG_COMPOUND)) {
                    check("entity type", ((CompoundTag) boss).getString("type"), file);
                }
            }
            for (Tag entry : root.getList("entities", Tag.TAG_COMPOUND)) {
                String type = ((CompoundTag) entry).getCompound("nbt").getString("id");
                if (!mods.contains(new ResourceLocation(type).getNamespace())) {
                    check("entity type", type, file);
                }
            }
        }
        nothingMissing();
    }

    @Test
    void lootTablesNameRealItems() throws IOException {
        for (Path file : files(ours.resolve("loot_tables"), ".json")) {
            for (JsonElement pool : json(file).getAsJsonArray("pools")) {
                checkEntries(pool.getAsJsonObject().getAsJsonArray("entries"), file);
            }
        }
        nothingMissing();
    }

    @Test
    void tagsNameRealThings() throws IOException {
        Map<String, String> kinds = Map.of("blocks", "block", "items", "item", "entity_types", "entity type",
                "worldgen/biome", "biome", "worldgen/structure", "structure");
        int found = 0;
        try (Stream<Path> namespaces = Files.list(data)) {
            for (Path namespace : namespaces.toList()) {
                for (var kind : kinds.entrySet()) {
                    Path folder = namespace.resolve("tags").resolve(kind.getKey());
                    if (Files.notExists(folder)) {
                        continue;
                    }
                    for (Path file : files(folder, ".json")) {
                        found++;
                        for (JsonElement value : json(file).getAsJsonArray("values")) {
                            if (value.isJsonObject() && !value.getAsJsonObject().get("required").getAsBoolean()) {
                                continue;
                            }
                            String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                            if (id.startsWith("#")) {
                                checkTag(kind.getKey(), id.substring(1), file);
                            } else {
                                check(kind.getValue(), id, file);
                            }
                        }
                    }
                }
            }
        }
        assertEquals(files(data, ".json").stream().filter(p -> path(data, p).matches("[^/]+/tags/.*")).count(), found, "some tags are in a folder the game doesn't read");
        nothingMissing();
    }

    @Test
    void worldgenNamesRealThings() throws IOException {
        for (Path file : files(ours.resolve("worldgen/structure"), ".json")) {
            JsonObject structure = json(file);
            checkTag("worldgen/biome", structure.get("biomes").getAsString().substring(1), file);
            check("template pool", structure.get("start_pool"), file);
            if (structure.has("fluid")) {
                check("fluid", structure.get("fluid"), file);
            }
            for (JsonElement addition : array(structure, "additions")) {
                checkElement(addition.getAsJsonObject().getAsJsonObject("element"), file);
            }
        }
        for (Path file : files(ours.resolve("worldgen/structure_set"), ".json")) {
            JsonObject set = json(file);
            for (JsonElement entry : set.getAsJsonArray("structures")) {
                check("structure", entry.getAsJsonObject().get("structure"), file);
            }
            for (JsonElement entry : array(set.getAsJsonObject("placement"), "exclude")) {
                String excluded = entry.getAsJsonObject().get("set").getAsString();
                if (excluded.startsWith("#")) {
                    checkTag("worldgen/structure", excluded.substring(1), file);
                } else if (!excluded.startsWith("vaelith:")) {
                    check("structure set", excluded, file);
                }
            }
        }
        for (Path file : files(ours.resolve("worldgen/template_pool"), ".json")) {
            JsonObject pool = json(file);
            check("template pool", pool.get("fallback"), file);
            for (JsonElement entry : pool.getAsJsonArray("elements")) {
                checkElement(entry.getAsJsonObject().getAsJsonObject("element"), file);
            }
        }
        for (Path file : files(ours.resolve("worldgen/processor_list"), ".json")) {
            for (JsonElement processor : json(file).getAsJsonArray("processors")) {
                if (processor.getAsJsonObject().has("footing")) {
                    check("block", processor.getAsJsonObject().get("footing"), file);
                }
            }
        }
        for (Path file : files(ours.resolve("dimension"), ".json")) {
            JsonObject dimension = json(file);
            check("dimension type", dimension.get("type"), file);
            JsonObject settings = dimension.getAsJsonObject("generator").getAsJsonObject("settings");
            check("biome", settings.get("biome"), file);
            for (JsonElement layer : settings.getAsJsonArray("layers")) {
                check("block", layer.getAsJsonObject().get("block"), file);
            }
        }
        for (Path file : files(ours.resolve("dimension_type"), ".json")) {
            checkTag("blocks", json(file).get("infiniburn").getAsString().substring(1), file);
        }
        nothingMissing();
    }

    @Test
    void vaelithEnginesNameRealBossesAndLairs() throws IOException {
        for (Path file : files(data.resolve("vaelith/vaelith/kingdom_engines"), ".json")) {
            for (JsonElement engine : json(file).getAsJsonArray("engines")) {
                check("entity type", engine.getAsJsonObject().get("entity_type"), file);
                checkTag("worldgen/structure", engine.getAsJsonObject().get("site_structure_tag").getAsString(), file);
            }
        }
        nothingMissing();
    }

    private static Map<String, Set<String>> modsNeededByTemplates() throws IOException {
        Map<String, Set<String>> mods = new HashMap<>();
        for (Path file : files(ours.resolve("worldgen/structure"), ".json")) {
            for (JsonElement entry : array(json(file), "additions")) {
                JsonObject addition = entry.getAsJsonObject();
                Set<String> needed = mods.computeIfAbsent(addition.getAsJsonObject("element").get("location").getAsString(), t -> new HashSet<>());
                array(addition, "required_mods").forEach(mod -> needed.add(mod.getAsString()));
            }
        }
        return mods;
    }

    private void checkElement(JsonObject element, Path file) {
        check("template", element.get("location"), file);
        check("processor list", element.get("processors"), file);
    }

    private void checkEntries(JsonArray entries, Path file) {
        for (JsonElement e : entries) {
            JsonObject entry = e.getAsJsonObject();
            switch (entry.get("type").getAsString()) {
                case "minecraft:item" -> check("item", entry.get("name"), file);
                case "minecraft:loot_table" -> check("loot table", entry.get("name"), file);
                case "minecraft:tag" -> checkTag("items", entry.get("name").getAsString(), file);
                case "minecraft:empty" -> {
                }
                case "minecraft:alternatives", "minecraft:group", "minecraft:sequence" -> checkEntries(entry.getAsJsonArray("children"), file);
                default -> missing.add("entry type " + entry.get("type").getAsString() + " in " + path(data, file));
            }
        }
    }

    private void checkProperties(String name, CompoundTag properties, Path file) {
        Block block = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(name)).orElse(null);
        if (block == null) {
            return;
        }
        for (String key : properties.getAllKeys()) {
            Property<?> property = block.getStateDefinition().getProperty(key);
            if (property == null || property.getValue(properties.getString(key)).isEmpty()) {
                missing.add("block state " + name + "[" + key + "=" + properties.getString(key) + "] in " + path(data, file));
            }
        }
    }

    private void check(String kind, JsonElement id, Path file) {
        check(kind, id.getAsString(), file);
    }

    private void check(String kind, String id, Path file) {
        if (!KNOWN.get(kind).contains(id)) {
            missing.add(kind + " " + id + " in " + path(data, file));
        }
    }

    private void checkTag(String folder, String tag, Path file) {
        ResourceLocation id = new ResourceLocation(tag);
        String path = "data/" + id.getNamespace() + "/tags/" + folder + "/" + id.getPath() + ".json";
        if (getClass().getClassLoader().getResource(path) == null) {
            missing.add("tag #" + tag + " in " + path(data, file));
        }
    }

    private void nothingMissing() {
        assertTrue(missing.isEmpty(), "these don't exist:\n" + String.join("\n", missing));
    }

    private static void know(String kind, String id) {
        KNOWN.computeIfAbsent(kind, k -> new HashSet<>()).add(id);
    }

    private static void knowFiles(String kind, String folder, String ending) throws IOException {
        for (Path file : files(ours.resolve(folder), ending)) {
            know(kind, id(ours.resolve(folder), file, ending));
        }
    }

    private static List<Path> files(Path folder, String ending) throws IOException {
        try (Stream<Path> walk = Files.walk(folder)) {
            List<Path> files = walk.filter(p -> p.toString().endsWith(ending)).toList();
            assertFalse(files.isEmpty(), "found nothing in " + folder);
            return files;
        }
    }

    private static String id(Path folder, Path file, String ending) {
        String path = path(folder, file);
        return "beastwright:" + path.substring(0, path.length() - ending.length());
    }

    private static String path(Path folder, Path file) {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    private static JsonArray array(JsonObject json, String key) {
        return json.has(key) ? json.getAsJsonArray(key) : new JsonArray();
    }

    private static JsonObject json(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
