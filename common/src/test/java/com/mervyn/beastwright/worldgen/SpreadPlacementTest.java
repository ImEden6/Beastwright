package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.worldgen.SpreadPlacement.Exclude;
import com.mervyn.beastwright.worldgen.SpreadPlacement.Exclusion;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpreadPlacementTest {

    private static final TagKey<Structure> LAIRS = TagKey.create(Registries.STRUCTURE, ResourceLocation.parse("beastwright:lairs"));
    private static final List<Exclude> EXCLUDE = List.of(
            new Exclude("vaelith:dominion_kingdom", 16),
            new Exclude("vaelith:celestial_kingdom", 16),
            new Exclude("#beastwright:lairs", 8)
    );

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Structure structure() {
        return new Structure(new Structure.StructureSettings(HolderSet.direct(), Map.of(), GenerationStep.Decoration.UNDERGROUND_STRUCTURES, TerrainAdjustment.NONE)) {
            @Override
            protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
                return Optional.empty();
            }

            @Override
            public StructureType<?> type() {
                return null;
            }
        };
    }

    private static final class World {
        final MappedRegistry<Structure> structures = new MappedRegistry<>(Registries.STRUCTURE, Lifecycle.stable());
        final MappedRegistry<StructureSet> sets = new MappedRegistry<>(Registries.STRUCTURE_SET, Lifecycle.stable());
        final List<Holder<Structure>> lairs = new ArrayList<>();

        Holder<StructureSet> add(String id, StructurePlacement placement, boolean lair) {
            Holder<Structure> structure = structures.register(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(id)), structure(), RegistrationInfo.BUILT_IN);
            if (lair) {
                lairs.add(structure);
            }
            return sets.register(ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.parse(id)),
                    new StructureSet(structure, placement), RegistrationInfo.BUILT_IN);
        }

        List<Holder<StructureSet>> possible() {
            structures.bindTags(Map.of(LAIRS, List.copyOf(lairs)));
            structures.freeze();
            sets.freeze();
            return sets.holders().map(h -> (Holder<StructureSet>) h).toList();
        }
    }

    private static SpreadPlacement lair(int salt) {
        return new SpreadPlacement(salt, 56, 28, RandomSpreadType.LINEAR, EXCLUDE);
    }

    private static RandomSpreadStructurePlacement plain() {
        return new RandomSpreadStructurePlacement(32, 8, RandomSpreadType.LINEAR, 1);
    }

    private static List<String> ids(List<Exclusion> exclusions) {
        return exclusions.stream().map(e -> e.set().unwrapKey().orElseThrow().location() + "@" + e.chunks()).toList();
    }

    @Test
    void kingdomsAndEarlierLairsAreExcludedWhenPresent() {
        World world = new World();
        world.add("vaelith:dominion_kingdom", plain(), false);
        world.add("vaelith:celestial_kingdom", plain(), false);
        world.add("beastwright:lair/belfry_colossus", lair(1), true);
        SpreadPlacement drill = lair(2);
        world.add("beastwright:lair/colossus_marionette", drill, true);
        world.add("beastwright:lair/victorian_dragon", lair(3), true);
        world.add("minecraft:village", plain(), false);

        List<String> excluded = ids(drill.resolve(world.possible()));

        assertTrue(excluded.contains("vaelith:dominion_kingdom@16"), excluded.toString());
        assertTrue(excluded.contains("vaelith:celestial_kingdom@16"), excluded.toString());
        assertTrue(excluded.contains("beastwright:lair/belfry_colossus@8"), excluded.toString());
        assertEquals(3, excluded.size(), excluded.toString());
    }

    @Test
    void missingSetsAreSkippedSilently() {
        World world = new World();
        SpreadPlacement chapel = lair(4);
        world.add("beastwright:lair/stained_glass_moth", chapel, true);
        world.add("minecraft:village", plain(), false);

        assertTrue(chapel.resolve(world.possible()).isEmpty());
    }

    @Test
    void lairsNeverExcludeEachOtherBothWays() {
        World world = new World();
        SpreadPlacement a = lair(5);
        SpreadPlacement b = lair(6);
        world.add("beastwright:lair/a", a, true);
        world.add("beastwright:lair/b", b, true);
        List<Holder<StructureSet>> possible = world.possible();

        assertTrue(ids(a.resolve(possible)).isEmpty());
        assertEquals(List.of("beastwright:lair/a@8"), ids(b.resolve(possible)));
    }

    @Test
    void codecReadsTheSpecJson() {
        var json = com.google.gson.JsonParser.parseString("""
                {
                  "spacing": 56,
                  "separation": 28,
                  "salt": 0,
                  "exclude": [
                    { "set": "vaelith:dominion_kingdom", "chunks": 16 },
                    { "set": "vaelith:celestial_kingdom", "chunks": 16 },
                    { "set": "#beastwright:lairs", "chunks": 8 }
                  ]
                }""");
        SpreadPlacement placement = SpreadPlacement.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(56, placement.spacing());
        assertEquals(28, placement.separation());
    }
}
