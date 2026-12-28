package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public abstract class ConfiguredLair extends Structure {

    private Identifier id;
    private int most = BWConfig.NO_LIMIT;
    private HolderSet<Biome> biomes;

    protected ConfiguredLair(StructureSettings settings) {
        super(settings);
    }

    public static void configure(RegistryAccess registries) {
        BWConfig config = BWConfig.get();
        Registry<Structure> structures = registries.lookupOrThrow(Registries.STRUCTURE);
        config.lairs().keySet().stream().filter(id -> !(structures.getValue(id) instanceof ConfiguredLair))
                .forEach(id -> Constants.LOG.warn("The config names a lair that doesn't exist: {}", id));
        config.bosses().keySet().stream().filter(id -> !BuiltInRegistries.ENTITY_TYPE.containsKey(id))
                .forEach(id -> Constants.LOG.warn("The config names a boss that doesn't exist: {}", id));
        structures.listElements().forEach(holder -> {
            if (holder.value() instanceof ConfiguredLair lair) {
                lair.id = holder.key().identifier();
                lair.most = config.most(lair.id);
                BWConfig.Lair own = config.lairs().get(lair.id);
                lair.biomes = own == null ? null : own.biomes().map(names -> find(registries.lookupOrThrow(Registries.BIOME), names)).orElse(null);
            }
        });
        for (StructureSet set : registries.lookupOrThrow(Registries.STRUCTURE_SET)) {
            if (set.placement() instanceof SpreadPlacement placement) {
                set.structures().getFirst().structure().unwrapKey().ifPresent(key -> placement.spreadOut(config.spacing(key.identifier())));
            }
        }
    }

    private static HolderSet<Biome> find(Registry<Biome> registry, List<ExtraCodecs.TagOrElementLocation> names) {
        Set<Holder<Biome>> found = new LinkedHashSet<>();
        for (ExtraCodecs.TagOrElementLocation name : names) {
            int before = found.size();
            if (name.tag()) {
                registry.getTagOrEmpty(TagKey.create(Registries.BIOME, name.id())).forEach(found::add);
            } else {
                registry.get(name.id()).ifPresent(found::add);
            }
            if (found.size() == before) {
                Constants.LOG.warn("The config names a biome that adds nothing: {}", name);
            }
        }
        return HolderSet.direct(List.copyOf(found));
    }

    @Override
    public HolderSet<Biome> biomes() {
        return biomes != null ? biomes : super.biomes();
    }

    @Override
    protected final Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return LairCount.hasRoom(id, most, context.chunkPos()) ? findSpot(context) : Optional.empty();
    }

    protected abstract Optional<GenerationStub> findSpot(GenerationContext context);

    @Override
    public StructureStart generate(Holder<Structure> selected, ResourceKey<Level> dimension, RegistryAccess registries, ChunkGenerator generator, BiomeSource biomeSource, RandomState random, StructureTemplateManager templates,
                                   long seed, ChunkPos chunk, int references, LevelHeightAccessor heights, Predicate<Holder<Biome>> validBiome) {
        StructureStart start = super.generate(selected, dimension, registries, generator, biomeSource, random, templates, seed, chunk, references, heights, validBiome);
        return !start.isValid() || LairCount.take(id, most, chunk) ? start : StructureStart.INVALID_START;
    }
}
