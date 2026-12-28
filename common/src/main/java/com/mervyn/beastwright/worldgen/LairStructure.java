package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWStructures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Optional;

public class LairStructure extends ConfiguredLair {

    public static final int SURFACE_MARGIN = 8;

    public enum Surface implements StringRepresentable {
        BURIED("buried"),
        OCEAN_FLOOR("ocean_floor");

        public static final Codec<Surface> CODEC = StringRepresentable.fromEnum(Surface::values);
        private final String name;

        Surface(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<LairStructure> CODEC = RecordCodecBuilder.<LairStructure>mapCodec(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            Codec.intRange(0, 20).optionalFieldOf("size", 0).forGetter(s -> s.size),
            HeightProvider.CODEC.optionalFieldOf("start_height").forGetter(s -> s.startHeight),
            Vec3i.CODEC.fieldOf("cavern").forGetter(s -> s.cavern),
            Codec.intRange(0, 32).optionalFieldOf("margin", 6).forGetter(s -> s.margin),
            BuiltInRegistries.FLUID.byNameCodec().optionalFieldOf("fluid", Fluids.EMPTY).forGetter(s -> s.fluid),
            Surface.CODEC.optionalFieldOf("surface", Surface.BURIED).forGetter(s -> s.surface)
    ).apply(i, LairStructure::new)).validate(s -> s.surface == Surface.BURIED && s.startHeight.isEmpty()
            ? DataResult.error(() -> "a buried lair needs start_height")
            : DataResult.success(s));

    private final Holder<StructureTemplatePool> startPool;
    private final int size;
    private final Optional<HeightProvider> startHeight;
    private final Vec3i cavern;
    private final int margin;
    private final Fluid fluid;
    private final Surface surface;

    public LairStructure(
            StructureSettings settings,
            Holder<StructureTemplatePool> startPool,
            int size,
            Optional<HeightProvider> startHeight,
            Vec3i cavern,
            int margin,
            Fluid fluid,
            Surface surface
    ) {
        super(settings);
        this.startPool = startPool;
        this.size = size;
        this.startHeight = startHeight;
        this.cavern = cavern;
        this.margin = margin;
        this.fluid = fluid;
        this.surface = surface;
    }

    @Override
    protected Optional<GenerationStub> findSpot(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        int y = surface == Surface.OCEAN_FLOOR
                ? context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState())
                : startHeight.orElseThrow().sample(context.random(), new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor()));
        LiquidSettings liquid = fluid == Fluids.WATER ? LiquidSettings.APPLY_WATERLOGGING : LiquidSettings.IGNORE_WATERLOGGING;
        Optional<GenerationStub> jigsaw = JigsawPlacement.addPieces(context, startPool, Optional.empty(), size, new BlockPos(x, y, z),
                false, Optional.empty(), new JigsawStructure.MaxDistance(128), PoolAliasLookup.EMPTY, DimensionPadding.ZERO, liquid);
        if (jigsaw.isEmpty()) {
            return Optional.empty();
        }
        List<StructurePiece> pieces = jigsaw.get().getPiecesBuilder().build().pieces();
        BoundingBox bounds = StructurePiece.createBoundingBox(pieces.stream());
        LairCavern shape = LairCavern.around(
                Math.max(cavern.getX(), bounds.getXSpan() + 2 * margin),
                Math.max(cavern.getY(), bounds.getYSpan() + margin),
                Math.max(cavern.getZ(), bounds.getZSpan() + 2 * margin),
                context.seed() ^ chunk.pack()
        );
        int cx = (bounds.minX() + bounds.maxX() + 1) / 2;
        int cz = (bounds.minZ() + bounds.maxZ() + 1) / 2;
        int floor = LairCavern.floorFor(bounds.minY());
        if (surface == Surface.BURIED) {
            int sx = (int) (shape.radiusX() * 0.8);
            int sz = (int) (shape.radiusZ() * 0.8);
            int ground = Integer.MAX_VALUE;
            for (int ix = -1; ix <= 1; ix++) {
                for (int iz = -1; iz <= 1; iz++) {
                    ground = Math.min(ground, context.chunkGenerator().getFirstOccupiedHeight(
                            cx + ix * sx, cz + iz * sz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));
                }
            }
            int drop = floor + shape.top() + LairCavern.SHELL + SURFACE_MARGIN - ground;
            if (drop > 0) {
                pieces.forEach(p -> p.move(0, -drop, 0));
                floor -= drop;
            }
            if (floor < context.heightAccessor().getMinY() + 8) {
                return Optional.empty();
            }
            int biomeY = QuartPos.fromBlock(floor + 4);
            for (int ix = -1; ix <= 1; ix++) {
                for (int iz = -1; iz <= 1; iz++) {
                    var biome = context.biomeSource().getNoiseBiome(
                            QuartPos.fromBlock(cx + ix * sx), biomeY, QuartPos.fromBlock(cz + iz * sz), context.randomState().sampler());
                    if (biome.is(Biomes.DEEP_DARK)) {
                        return Optional.empty();
                    }
                }
            }
        }
        LairCavernPiece hollow = new LairCavernPiece(cx, floor, cz, shape, fluid, surface == Surface.OCEAN_FLOOR, lava(context, pieces));
        BlockPos center = new BlockPos(cx, floor + 2, cz);
        return Optional.of(new GenerationStub(center, builder -> {
            builder.addPiece(hollow);
            pieces.forEach(builder::addPiece);
        }));
    }

    private static LongSet lava(GenerationContext context, List<StructurePiece> pieces) {
        LongSet lava = new LongOpenHashSet();
        for (StructurePiece piece : pieces) {
            if (piece instanceof PoolElementStructurePiece part) {
                CompoundTag element = (CompoundTag) StructurePoolElement.CODEC
                        .encodeStart(context.registryAccess().createSerializationContext(NbtOps.INSTANCE), part.getElement()).getOrThrow();
                context.structureTemplateManager().getOrCreate(Identifier.parse(element.getStringOr("location", "")))
                        .filterBlocks(part.getPosition(), new StructurePlaceSettings().setRotation(part.getRotation()), Blocks.LAVA)
                        .forEach(info -> lava.add(info.pos().asLong()));
            }
        }
        return lava;
    }

    @Override
    public StructureType<?> type() {
        return BWStructures.LAIR.get();
    }
}
