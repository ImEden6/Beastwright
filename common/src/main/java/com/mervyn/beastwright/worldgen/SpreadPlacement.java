package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWStructures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SpreadPlacement extends RandomSpreadStructurePlacement {

    public record Exclude(String set, int chunks) {
        public static final Codec<Exclude> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("set").forGetter(Exclude::set),
                Codec.intRange(1, 16).fieldOf("chunks").forGetter(Exclude::chunks)
        ).apply(i, Exclude::new));

        boolean isTag() {
            return set.startsWith("#");
        }

        ResourceLocation id() {
            return new ResourceLocation(isTag() ? set.substring(1) : set);
        }
    }

    public record Exclusion(Holder<StructureSet> set, int chunks) {
    }

    public static final Codec<SpreadPlacement> CODEC = ExtraCodecs.validate(RecordCodecBuilder.<SpreadPlacement>mapCodec(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(p -> p.salt()),
            Codec.intRange(0, 4096).fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
            Codec.intRange(0, 4096).fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
            RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(RandomSpreadStructurePlacement::spreadType),
            Exclude.CODEC.listOf().optionalFieldOf("exclude", List.of()).forGetter(p -> p.exclude)
    ).apply(i, SpreadPlacement::new)), p -> p.spacing() > p.separation()
            ? DataResult.success(p)
            : DataResult.error(() -> "Spacing has to be larger than separation")).codec();

    private final List<Exclude> exclude;
    private float apart = 1.0f;

    public SpreadPlacement(int salt, int spacing, int separation, RandomSpreadType spreadType, List<Exclude> exclude) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, Optional.empty(), spacing, separation, spreadType);
        this.exclude = exclude;
    }

    void spreadOut(float apart) {
        this.apart = apart;
    }

    @Override
    public int spacing() {
        return Math.max(Math.round(super.spacing() * apart), separation() + 1);
    }

    @Override
    public int separation() {
        return Math.round(super.separation() * apart);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        return new RandomSpreadStructurePlacement(spacing(), separation(), spreadType(), salt()).getPotentialStructureChunk(seed, x, z);
    }

    @Override
    public boolean isStructureChunk(ChunkGeneratorStructureState structureState, int x, int z) {
        return super.isStructureChunk(structureState, x, z) && applyInteractionsWithOtherStructures(structureState, x, z);
    }

    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState structureState, int x, int z) {
        for (Exclusion e : resolve(structureState.possibleStructureSets())) {
            if (structureState.hasStructureChunkInRange(e.set(), x, z, e.chunks())) {
                return false;
            }
        }
        return true;
    }

    // two spread lairs that exclude each other would ask each other forever, so only the one whose
    // set id sorts later yields; the earlier one never looks back at it
    public List<Exclusion> resolve(List<Holder<StructureSet>> possible) {
        String own = possible.stream()
                .filter(h -> h.value().placement() == this)
                .findFirst()
                .flatMap(Holder::unwrapKey)
                .map(k -> k.location().toString())
                .orElse(null);
        List<Exclusion> out = new ArrayList<>();
        for (Exclude e : exclude) {
            TagKey<Structure> tag = e.isTag() ? TagKey.create(Registries.STRUCTURE, e.id()) : null;
            for (Holder<StructureSet> set : possible) {
                StructureSet value = set.value();
                if (value.placement() == this) {
                    continue;
                }
                Optional<ResourceKey<StructureSet>> key = set.unwrapKey();
                boolean hit = tag != null
                        ? value.structures().stream().anyMatch(s -> s.structure().is(tag))
                        : key.isPresent() && key.get().location().equals(e.id());
                if (!hit) {
                    continue;
                }
                if (value.placement() instanceof SpreadPlacement && (own == null
                        || key.map(k -> k.location().toString().compareTo(own) > 0).orElse(true))) {
                    continue;
                }
                out.add(new Exclusion(set, e.chunks()));
            }
        }
        return out;
    }

    @Override
    public StructurePlacementType<?> type() {
        return BWStructures.SPREAD.get();
    }
}
