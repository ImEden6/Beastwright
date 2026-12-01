package com.mervyn.beastwright.worldgen;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.worldgen.PaletteFragments.Entry;
import com.mervyn.beastwright.worldgen.PaletteFragments.Fragment;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PaletteFragmentsTest {

    private static final ResourceLocation METAL = ResourceLocation.parse("beastwright:placeholder_metal");
    private static final ResourceLocation WALL = ResourceLocation.parse("beastwright:placeholder_wall");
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
              { "from": "beastwright:placeholder_metal", "to": [{ "block": "minecraft:iron_block" }] },
              { "from": "beastwright:placeholder_wall", "to": [{ "block": "minecraft:stone_bricks" }] }
            ] }""");
    private static final Fragment VAELITH = fragment("beastwright:foundry/vaelith", """
            { "required_mods": ["vaelith"], "priority": 10, "rules": [
              { "from": "beastwright:placeholder_wall", "to": [{ "block": "vaelith:ancient_stone_bricks" }] }
            ] }""");
    private static final Fragment CREATE = fragment("beastwright:foundry/create", """
            { "required_mods": ["create"], "priority": 20, "rules": [
              { "from": "beastwright:placeholder_metal", "to": [
                { "block": "create:brass_block", "weight": 3 }, { "block": "create:brass_casing", "weight": 1 } ] }
            ] }""");

    @Test
    void parsesWeightsModsAndPriority() {
        assertEquals(List.of("create"), CREATE.requiredMods());
        assertEquals(20, CREATE.priority());
        assertEquals(List.of(new Entry(ResourceLocation.parse("create:brass_block"), 3), new Entry(ResourceLocation.parse("create:brass_casing"), 1)),
                CREATE.rules().get(METAL));
        assertEquals(0, fragment("x:foundry/bare", "{ \"rules\": [] }").priority());
    }

    @Test
    void highestPriorityWinsPerPlaceholder() {
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, BLOCKS::contains);
        assertEquals(ResourceLocation.parse("create:brass_block"), merged.get(METAL).getFirst().block());
        assertEquals(2, merged.get(METAL).size());
        assertEquals(ResourceLocation.parse("vaelith:ancient_stone_bricks"), merged.get(WALL).getFirst().block());
    }

    @Test
    void orderOfLoadingDoesNotMatter() {
        assertEquals(
                PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, BLOCKS::contains),
                PaletteFragments.merge(List.of(VAELITH, DEFAULT, CREATE), mod -> true, BLOCKS::contains)
        );
    }

    @Test
    void missingModSkipsItsFragment() {
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), "vaelith"::equals, BLOCKS::contains);
        assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:iron_block"), 1)), merged.get(METAL));
        assertEquals(ResourceLocation.parse("vaelith:ancient_stone_bricks"), merged.get(WALL).getFirst().block());
    }

    @Test
    void missingBlockFallsThroughToNextFragment() {
        Set<ResourceLocation> noCasing = Set.of(ResourceLocation.parse("minecraft:iron_block"), ResourceLocation.parse("minecraft:stone_bricks"),
                ResourceLocation.parse("create:brass_block"));
        Map<ResourceLocation, List<Entry>> partial = PaletteFragments.merge(List.of(DEFAULT, CREATE), mod -> true, noCasing::contains);
        assertEquals(List.of(new Entry(ResourceLocation.parse("create:brass_block"), 3)), partial.get(METAL));

        Set<ResourceLocation> noCreate = Set.of(ResourceLocation.parse("minecraft:iron_block"), ResourceLocation.parse("minecraft:stone_bricks"));
        Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(List.of(DEFAULT, CREATE, VAELITH), mod -> true, noCreate::contains);
        assertEquals(List.of(new Entry(ResourceLocation.parse("minecraft:iron_block"), 1)), merged.get(METAL));
        assertEquals(ResourceLocation.parse("minecraft:stone_bricks"), merged.get(WALL).getFirst().block());
    }

    @Test
    void placeholderNobodyCanFillIsLeftOut() {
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
        ResourceLocation grate = ResourceLocation.parse("beastwright:placeholder_grate");
        for (String theme : themes) {
            Fragment defaults = loadResource(theme, "default");
            Fragment vaelith = loadResource(theme, "vaelith");
            assertEquals(List.of("vaelith"), vaelith.requiredMods(), theme);
            assertEquals(10, vaelith.priority(), theme);
            assertFalse(vaelith.rules().isEmpty(), theme);
            assertFalse(vaelith.rules().containsKey(grate), theme);
            for (List<Entry> entries : vaelith.rules().values()) {
                for (Entry entry : entries) {
                    assertEquals("vaelith", entry.block().getNamespace(), theme + " " + entry.block());
                }
            }
            Map<ResourceLocation, List<Entry>> withoutVaelith = PaletteFragments.merge(List.of(defaults, vaelith), mod -> false, id -> true);
            assertEquals(21, withoutVaelith.size(), theme);
            Map<ResourceLocation, List<Entry>> withVaelith = PaletteFragments.merge(List.of(defaults, vaelith), "vaelith"::equals, id -> true);
            assertEquals(21, withVaelith.size(), theme);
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
                new Spec("quark", List.of("quark"), 15, "quark"),
                new Spec("create", List.of("create"), 20, "create"),
                new Spec("supplementaries", List.of("supplementaries"), 25, "supplementaries"),
                new Spec("mcwroofs", List.of("mcwroofs"), 30, "mcwroofs"),
                new Spec("mcwwindows", List.of("mcwwindows"), 30, "mcwwindows"),
                new Spec("mcwlights", List.of("mcwlights"), 30, "mcwlights")
        );
        List<String> themes = List.of(
                "foundry", "cathedral", "theatre", "observatory", "kiln",
                "ballroom", "glasshouse", "coastal", "pumpworks"
        );
        for (String theme : themes) {
            List<Fragment> fragments = new ArrayList<>();
            for (Spec spec : specs) {
                Fragment fragment = loadResource(theme, spec.file());
                assertEquals(spec.requiredMods(), fragment.requiredMods(), theme + "/" + spec.file());
                assertEquals(spec.priority(), fragment.priority(), theme + "/" + spec.file());
                assertFalse(fragment.rules().isEmpty(), theme + "/" + spec.file());
                for (List<Entry> entries : fragment.rules().values()) {
                    for (Entry entry : entries) {
                        assertEquals(spec.namespace(), entry.block().getNamespace(),
                                theme + "/" + spec.file() + " " + entry.block());
                    }
                }
                fragments.add(fragment);
            }
            Map<ResourceLocation, List<Entry>> merged = PaletteFragments.merge(fragments, mod -> true, id -> true);
            assertEquals(21, merged.size(), theme);
            for (ResourceLocation placeholder : merged.keySet()) {
                Fragment winner = fragments.stream()
                        .filter(f -> f.rules().containsKey(placeholder))
                        .max(Comparator.comparingInt(Fragment::priority))
                        .orElseThrow();
                assertEquals(winner.rules().get(placeholder), merged.get(placeholder), theme + " " + placeholder);
            }
        }
    }
}
