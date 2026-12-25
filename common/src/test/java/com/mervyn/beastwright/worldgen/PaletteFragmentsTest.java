package com.mervyn.beastwright.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mervyn.beastwright.worldgen.PaletteFragments.Entry;
import com.mervyn.beastwright.worldgen.PaletteFragments.Fragment;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaletteFragmentsTest {

    private static final ResourceLocation METAL = ResourceLocation.parse("minecraft:iron_block");
    private static final ResourceLocation WALL = ResourceLocation.parse("minecraft:stone_bricks");
    private static final Set<ResourceLocation> BLOCKS = Set.of(
            ResourceLocation.parse("minecraft:iron_block"),
            ResourceLocation.parse("minecraft:stone_bricks"),
            ResourceLocation.parse("vaelith:ancient_stone_bricks"),
            ResourceLocation.parse("create:brass_block"),
            ResourceLocation.parse("create:brass_casing")
    );

    private static Fragment fragment(String id, String json) {
        return PaletteFragments.parse(ResourceLocation.parse(id), JsonParser.parseString(json).getAsJsonObject());
    }

    private static final Fragment DEFAULT = fragment("beastwright:foundry/default", """
            { "priority": 0, "rules": [
              { "from": "minecraft:iron_block", "to": [{ "block": "minecraft:iron_block" }] },
              { "from": "minecraft:stone_bricks", "to": [{ "block": "minecraft:stone_bricks" }] }
            ] }""");
    private static final Fragment VAELITH = fragment("beastwright:foundry/vaelith", """
            { "required_mods": ["vaelith"], "priority": 10, "rules": [
              { "from": "minecraft:stone_bricks", "to": [{ "block": "vaelith:ancient_stone_bricks" }] }
            ] }""");
    private static final Fragment CREATE = fragment("beastwright:foundry/create", """
            { "required_mods": ["create"], "priority": 20, "rules": [
              { "from": "minecraft:iron_block", "to": [
                { "block": "create:brass_block", "weight": 3 }, { "block": "create:brass_casing", "weight": 1 } ] }
            ] }""");

    @Test
    void parsesWeightsModsAndPriority() {
        assertEquals(List.of("create"), CREATE.requiredMods());
        assertEquals(20, CREATE.priority());
        assertEquals(List.of(new Entry(ResourceLocation.parse("create:brass_block"), false, 3), new Entry(ResourceLocation.parse("create:brass_casing"), false, 1)),
                CREATE.rules().get(METAL));
        assertEquals(0, fragment("x:foundry/bare", "{ \"rules\": [] }").priority());
    }

    @Test
    void highestPriorityWinsPerStandIn() {
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, e -> BLOCKS.contains(e.id()));
        assertEquals(ResourceLocation.parse("create:brass_block"), merged.get(METAL).getFirst().id());
        assertEquals(2, merged.get(METAL).size());
        assertEquals(ResourceLocation.parse("vaelith:ancient_stone_bricks"), merged.get(WALL).getFirst().id());
    }

    @Test
    void orderOfLoadingDoesNotMatter() {
        assertEquals(
                PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, e -> BLOCKS.contains(e.id())),
                PaletteFragments.merge(List.of(VAELITH, DEFAULT, CREATE), mod -> true, e -> BLOCKS.contains(e.id()))
        );
    }

    @Test
    void missingModSkipsItsFragment() {
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), "vaelith"::equals, e -> BLOCKS.contains(e.id()));
        assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:iron_block"), false, 1)), merged.get(METAL));
        assertEquals(ResourceLocation.parse("vaelith:ancient_stone_bricks"), merged.get(WALL).getFirst().id());
    }

    @Test
    void missingBlockFallsThroughToNextFragment() {
        Set<ResourceLocation> noCasing = Set.of(ResourceLocation.parse("minecraft:iron_block"), ResourceLocation.parse("minecraft:stone_bricks"),
                ResourceLocation.parse("create:brass_block"));
        Map<ResourceLocation, List<Entry>> partial = PaletteFragments.merge(List.of(DEFAULT, CREATE), mod -> true, e -> noCasing.contains(e.id()));
        assertEquals(List.of(new Entry(ResourceLocation.parse("create:brass_block"), false, 3)), partial.get(METAL));

        Set<ResourceLocation> noCreate = Set.of(ResourceLocation.parse("minecraft:iron_block"), ResourceLocation.parse("minecraft:stone_bricks"));
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, e -> noCreate.contains(e.id()));
        assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:iron_block"), false, 1)), merged.get(METAL));
        assertEquals(ResourceLocation.parse("minecraft:stone_bricks"), merged.get(WALL).getFirst().id());
    }

    @Test
    void standInNobodyCanFillIsLeftOut() {
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(CREATE), mod -> true, id -> false);
        assertFalse(merged.containsKey(METAL));
    }

    private static Fragment loadResource(String theme, String name) throws IOException {
        String path = "data/beastwright/beastwright/palette/" + theme + "/" + name + ".json";
        try (InputStream in = PaletteFragmentsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource: " + path);
            return PaletteFragments.parse(
                    ResourceLocation.parse("beastwright:" + theme + "/" + name),
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
            );
        }
    }

    @Test
    void shippedVaelithFragmentsParseAndMerge() throws IOException {
        List<String> themes = List.of(
                "foundry", "cathedral", "theatre", "observatory", "kiln",
                "ballroom", "glasshouse", "coastal", "pumpworks"
        );
        ResourceLocation grate = ResourceLocation.parse("minecraft:glass_pane");
        for (String theme : themes) {
            Fragment defaults = loadResource(theme, "default");
            Fragment vaelith = loadResource(theme, "vaelith");
            assertEquals(List.of("vaelith"), vaelith.requiredMods(), theme);
            assertEquals(10, vaelith.priority(), theme);
            assertFalse(vaelith.rules().isEmpty(), theme);
            assertFalse(vaelith.rules().containsKey(grate), theme);
            for (List<Entry> entries : vaelith.rules().values()) {
                for (Entry entry : entries) {
                    assertEquals("vaelith", entry.id().getNamespace(), theme + " " + entry.id());
                }
            }
            Map<ResourceLocation, List<Entry>> withoutVaelith = PaletteFragments.merge(List.of(defaults, vaelith), mod -> false, id -> true);
            int roles = defaults.rules().size();
            assertEquals(roles, withoutVaelith.size(), theme);
            Map<ResourceLocation, List<Entry>> withVaelith = PaletteFragments.merge(List.of(defaults, vaelith), "vaelith"::equals, id -> true);
            assertEquals(roles, withVaelith.size(), theme);
            for (Map.Entry<ResourceLocation, List<Entry>> rule : vaelith.rules().entrySet()) {
                assertEquals(rule.getValue(), withVaelith.get(rule.getKey()), theme + " " + rule.getKey());
            }
        }
    }

    @Test
    void shippedCompatFragmentsParseAndMerge() throws IOException {
        record Spec(String file, List<String> requiredMods, int priority, String namespace) {}
        List<Spec> specs = List.of(
                new Spec("default", List.of(), 0, "minecraft"),
                new Spec("vaelith", List.of("vaelith"), 10, "vaelith"),
                new Spec("quark", List.of("quark"), 20, "quark"),
                new Spec("create", List.of("create"), 15, "create"),
                new Spec("supplementaries", List.of("supplementaries"), 25, "supplementaries"),
                new Spec("mcwroofs", List.of("mcwroofs"), 5, "mcwroofs"),
                new Spec("mcwwindows", List.of("mcwwindows"), 30, "mcwwindows"),
                new Spec("mcwlights", List.of("mcwlights"), 30, "mcwlights")
        );
        Set<String> noMatchingBlocks = Set.of("observatory/mcwroofs", "kiln/create", "coastal/create");
        List<String> themes = List.of(
                "foundry", "cathedral", "theatre", "observatory", "kiln",
                "ballroom", "glasshouse", "coastal", "pumpworks"
        );
        for (String theme : themes) {
            List<Fragment> fragments = new ArrayList<>();
            for (Spec spec : specs) {
                if (noMatchingBlocks.contains(theme + "/" + spec.file())) {
                    continue;
                }
                Fragment fragment = loadResource(theme, spec.file());
                assertEquals(spec.requiredMods(), fragment.requiredMods(), theme + "/" + spec.file());
                assertEquals(spec.priority(), fragment.priority(), theme + "/" + spec.file());
                assertFalse(fragment.rules().isEmpty(), theme + "/" + spec.file());
                for (List<Entry> entries : fragment.rules().values()) {
                    for (Entry entry : entries) {
                        assertEquals(spec.namespace(), entry.id().getNamespace(),
                                theme + "/" + spec.file() + " " + entry.id());
                    }
                }
                fragments.add(fragment);
            }
            Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(fragments, mod -> true, id -> true);
            assertEquals(fragments.getFirst().rules().size(), merged.size(), theme);
            for (ResourceLocation standIn : merged.keySet()) {
                Fragment winner = fragments.stream()
                        .filter(f -> f.rules().containsKey(standIn))
                        .max(Comparator.comparingInt(Fragment::priority))
                        .orElseThrow();
                assertEquals(winner.rules().get(standIn), merged.get(standIn), theme + " " + standIn);
            }
        }
    }

    private static final ResourceLocation CRATE = ResourceLocation.parse("minecraft:observer");
    private static final ResourceLocation SACK = ResourceLocation.parse("minecraft:target");

    @Test
    void foodFallsBackToBarrelsWithoutFoodMods() throws IOException {
        for (String theme : List.of("coastal", "foundry", "glasshouse", "pumpworks", "pantry")) {
            List<Fragment> fragments = List.of(loadResource(theme, "default"), loadResource(theme, "food"));
            Map<ResourceLocation, List<Entry>> plain = PaletteFragments.merge(fragments, mod -> true, e -> !e.tag());
            assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:barrel"), false, 1)), plain.get(CRATE), theme);
            assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:hay_block"), false, 1)), plain.get(SACK), theme);

            Map<ResourceLocation, List<Entry>> modded = PaletteFragments.merge(fragments, mod -> true, e -> true);
            assertEquals(List.of("food_crates", "rare_food_crates"), modded.get(CRATE).stream().map(e -> e.id().getPath()).toList(), theme);
            assertTrue(modded.get(CRATE).stream().allMatch(Entry::tag), theme);
            assertEquals(List.of("food_sacks"), modded.get(SACK).stream().map(e -> e.id().getPath()).toList(), theme);
        }
    }

    @Test
    void tagsAndBlocksShareARule() {
        Fragment mixed = fragment("beastwright:foundry/mixed", """
                { "rules": [ { "from": "minecraft:observer", "to": [{ "tag": "beastwright:food_crates", "weight": 4 }, { "block": "minecraft:barrel" }] } ] }""");
        assertEquals(List.of(new Entry(ResourceLocation.parse("beastwright:food_crates"), true, 4), new Entry(ResourceLocation.parse("minecraft:barrel"), false, 1)),
                mixed.rules().get(CRATE));
    }

    @Test
    void rareTagComesUpAsOftenAsItsWeight() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        PaletteFragments.Pool pool = new PaletteFragments.Pool(List.of(List.of(Blocks.BARREL, Blocks.HAY_BLOCK), List.of(Blocks.GOLD_BLOCK)), new int[]{30, 1}, 31);
        RandomSource random = RandomSource.create(7);
        Map<Block, Integer> picks = new HashMap<>();
        for (int i = 0; i < 31000; i++) {
            picks.merge(pool.pick(random), 1, Integer::sum);
        }
        assertEquals(1000, picks.get(Blocks.GOLD_BLOCK), 150);
        assertEquals(15000, picks.get(Blocks.BARREL), 600);
        assertEquals(15000, picks.get(Blocks.HAY_BLOCK), 600);
    }

    @Test
    void foodTagsSkipMissingModsAndOddCrates() throws IOException {
        Set<String> odd = Set.of("cratedelight:gunpowder_bag", "cratedelight:glowberry_crate", "cratedelight:poisonous_potato_crate",
                "cratedelight:carrot_crate", "cratedelight:potato_crate", "cratedelight:beetroot_crate",
                "cratedelight:peanut_crate", "cratedelight:salt_bag", "cratedelight:ground_cinnamon_bag", "cratedelight:blueberry_crate",
                "quark:glowberry_sack", "quark:gunpowder_sack", "quark:nether_wart_sack");
        for (String tag : List.of("block/food_crates", "block/rare_food_crates", "block/food_sacks", "block/garden_crops", "item/pantry_food")) {
            try (InputStream in = PaletteFragmentsTest.class.getClassLoader().getResourceAsStream("data/beastwright/tags/" + tag + ".json")) {
                for (JsonElement value : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("values")) {
                    if (value.isJsonPrimitive()) {
                        assertTrue(value.getAsString().startsWith("minecraft:"), tag + " needs " + value);
                        continue;
                    }
                    assertFalse(value.getAsJsonObject().get("required").getAsBoolean(), tag + " needs " + value);
                    assertFalse(odd.contains(value.getAsJsonObject().get("id").getAsString()), tag + " has " + value);
                }
            }
        }
    }
}
