package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.registry.BWStructures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SurfaceLairStructure extends Structure {

    private static final int GRID = 8;
    private static final int MAX_STEP = 4;
    private static final double SHORE_WATER = 0.25;
    private static final List<BlockPos> SHIFTS = BlockPos.betweenClosedStream(-2, 0, -2, 2, 0, 2)
            .map(p -> p.multiply(2 * GRID))
            .sorted(Comparator.comparingDouble(p -> p.distSqr(BlockPos.ZERO)))
            .toList();

    public record Addition(List<String> requiredMods, List<Rotation> rotations, Vec3i offset, StructurePoolElement element) {

        public static final Codec<Addition> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.listOf().optionalFieldOf("required_mods", List.of()).forGetter(Addition::requiredMods),
                Rotation.CODEC.listOf().optionalFieldOf("rotations", List.of(Rotation.values())).forGetter(Addition::rotations),
                Vec3i.CODEC.fieldOf("offset").forGetter(Addition::offset),
                StructurePoolElement.CODEC.fieldOf("element").forGetter(Addition::element)
        ).apply(i, Addition::new));
    }

    public static final MapCodec<SurfaceLairStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            Vec3i.CODEC.fieldOf("door").forGetter(s -> s.door),
            Codec.intRange(0, 32).fieldOf("max_cut").forGetter(s -> s.maxCut),
            Codec.intRange(0, 32).fieldOf("max_fill").forGetter(s -> s.maxFill),
            Codec.BOOL.optionalFieldOf("shore", false).forGetter(s -> s.shore),
            Addition.CODEC.listOf().optionalFieldOf("additions", List.of()).forGetter(s -> s.additions)
    ).apply(i, SurfaceLairStructure::new));

    private final Holder<StructureTemplatePool> startPool;
    private final Vec3i door;
    private final int maxCut;
    private final int maxFill;
    private final boolean shore;
    private final List<Addition> additions;

    public SurfaceLairStructure(
            StructureSettings settings,
            Holder<StructureTemplatePool> startPool,
            Vec3i door,
            int maxCut,
            int maxFill,
            boolean shore,
            List<Addition> additions
    ) {
        super(settings);
        this.startPool = startPool;
        this.door = door;
        this.maxCut = maxCut;
        this.maxFill = maxFill;
        this.shore = shore;
        this.additions = additions;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        BlockPos middle = new BlockPos(chunk.getMiddleBlockX(), 0, chunk.getMiddleBlockZ());
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(
                QuartPos.fromBlock(middle.getX()), QuartPos.fromBlock(context.heightAccessor().getMaxBuildHeight()), QuartPos.fromBlock(middle.getZ()), context.randomState().sampler()))) {
            return Optional.empty();
        }
        Long2IntMap heights = new Long2IntOpenHashMap();
        int sea = context.chunkGenerator().getSeaLevel() - 1;
        int highest = shore ? sea + MAX_STEP : context.heightAccessor().getMaxBuildHeight();
        StructurePoolElement element = startPool.value().getRandomTemplate(context.random());
        List<Rotation> rotations = Rotation.getShuffled(context.random());
        for (BlockPos shift : SHIFTS) {
            for (Rotation rotation : rotations) {
                BlockPos site = middle.offset(shift);
                BoundingBox size = element.getBoundingBox(context.structureTemplateManager(), BlockPos.ZERO, rotation);
                List<BlockPos> samples = samples(site, size);
                if (!canFit(heights, samples, sea, sea, highest)) {
                    continue;
                }
                BlockPos corner = site.subtract(size.getCenter().atY(0));
                BlockPos step = StructureTemplate.transform(new BlockPos(door), Mirror.NONE, rotation, BlockPos.ZERO).offset(corner);
                int floor = ground(context, heights, step);
                if (floor < sea || floor > highest || !canFit(heights, samples, sea, floor, floor)) {
                    continue;
                }
                BlockPos approach = step.relative(Direction.getNearest(step.getX() - site.getX(), 0, step.getZ() - site.getZ()), GRID);
                if (Math.abs(ground(context, heights, approach) - floor) <= MAX_STEP && fits(context, heights, samples, sea, floor)) {
                    BlockPos pos = corner.atY(floor);
                    List<PoolElementStructurePiece> pieces = pieces(context.structureTemplateManager(), element, pos, rotation);
                    return Optional.of(new GenerationStub(middle.atY(ground(context, heights, middle)), builder -> pieces.forEach(builder::addPiece)));
                }
            }
        }
        return Optional.empty();
    }

    public List<PoolElementStructurePiece> pieces(StructureTemplateManager templates, StructurePoolElement element, BlockPos pos, Rotation rotation) {
        List<PoolElementStructurePiece> pieces = new ArrayList<>();
        pieces.add(piece(templates, element, pos, rotation));
        for (Addition addition : additions) {
            if (addition.rotations().contains(rotation) && addition.requiredMods().stream().allMatch(Services.PLATFORM::isModLoaded)) {
                BlockPos offset = StructureTemplate.transform(new BlockPos(addition.offset()), Mirror.NONE, rotation, BlockPos.ZERO);
                pieces.add(piece(templates, addition.element(), pos.offset(offset), rotation));
            }
        }
        return pieces;
    }

    private static PoolElementStructurePiece piece(StructureTemplateManager templates, StructurePoolElement element, BlockPos pos, Rotation rotation) {
        return new PoolElementStructurePiece(templates, element, pos, element.getGroundLevelDelta(), rotation,
                element.getBoundingBox(templates, pos, rotation), LiquidSettings.IGNORE_WATERLOGGING);
    }

    private static List<BlockPos> samples(BlockPos site, BoundingBox size) {
        int rx = (size.getXSpan() / 2 + GRID / 2) / GRID;
        int rz = (size.getZSpan() / 2 + GRID / 2) / GRID;
        return BlockPos.betweenClosedStream(-rx, 0, -rz, rx, 0, rz)
                .map(p -> site.offset(p.multiply(GRID)))
                .sorted(Comparator.comparingDouble(p -> -p.distSqr(site)))
                .toList();
    }

    private boolean canFit(Long2IntMap heights, List<BlockPos> samples, int sea, int lowest, int highest) {
        int dry = 0;
        for (BlockPos pos : samples) {
            long key = ChunkPos.asLong(pos.getX(), pos.getZ());
            if (heights.containsKey(key)) {
                int ground = heights.get(key);
                lowest = Math.max(lowest, ground - maxCut);
                highest = Math.min(highest, ground + maxFill);
                if (ground >= sea) {
                    dry++;
                }
            }
        }
        return lowest <= highest && (!shore || dry <= (1 - SHORE_WATER) * samples.size());
    }

    private boolean fits(GenerationContext context, Long2IntMap heights, List<BlockPos> samples, int sea, int floor) {
        for (BlockPos pos : samples) {
            ground(context, heights, pos);
            if (!canFit(heights, samples, sea, floor, floor)) {
                return false;
            }
        }
        return true;
    }

    private static int ground(GenerationContext context, Long2IntMap heights, BlockPos pos) {
        return heights.computeIfAbsent(ChunkPos.asLong(pos.getX(), pos.getZ()), k -> context.chunkGenerator().getFirstOccupiedHeight(
                pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));
    }

    @Override
    public StructureType<?> type() {
        return BWStructures.SURFACE_LAIR.get();
    }
}
