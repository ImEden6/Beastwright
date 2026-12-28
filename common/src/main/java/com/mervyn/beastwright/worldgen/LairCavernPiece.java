package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWStructures;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class LairCavernPiece extends StructurePiece {

    private static final int SPILL = 16;
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();

    private final int centerX;
    private final int centerZ;
    private final int floorY;
    private final LairCavern cavern;
    private final Fluid fluid;
    private final boolean seabed;
    private final LongSet lava;

    public LairCavernPiece(int centerX, int floorY, int centerZ, LairCavern cavern, Fluid fluid, boolean seabed, LongSet lava) {
        super(BWStructures.LAIR_CAVERN.get(), 0, box(centerX, floorY, centerZ, cavern));
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.floorY = floorY;
        this.cavern = cavern;
        this.fluid = fluid;
        this.seabed = seabed;
        this.lava = lava;
    }

    public LairCavernPiece(CompoundTag tag) {
        super(BWStructures.LAIR_CAVERN.get(), tag);
        this.centerX = tag.getIntOr("CX", 0);
        this.centerZ = tag.getIntOr("CZ", 0);
        this.floorY = tag.getIntOr("FY", 0);
        this.cavern = new LairCavern(tag.getIntOr("RX", 0), tag.getIntOr("RZ", 0), tag.getIntOr("H", 0), tag.getLongOr("Seed", 0));
        this.fluid = BuiltInRegistries.FLUID.getValue(Identifier.parse(tag.getStringOr("Fluid", "")));
        this.seabed = tag.getBooleanOr("Seabed", false);
        this.lava = new LongOpenHashSet(tag.getLongArray("Lava").orElse(new long[0]));
    }

    private static BoundingBox box(int cx, int fy, int cz, LairCavern cavern) {
        int e = cavern.extent();
        return new BoundingBox(cx - e, fy - LairCavern.FOUNDATION, cz - e, cx + e, fy + cavern.top() + LairCavern.SHELL, cz + e);
    }

    public LairCavern cavern() {
        return cavern;
    }

    public int floorY() {
        return floorY;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", centerX);
        tag.putInt("CZ", centerZ);
        tag.putInt("FY", floorY);
        tag.putInt("RX", cavern.radiusX());
        tag.putInt("RZ", cavern.radiusZ());
        tag.putInt("H", cavern.height());
        tag.putLong("Seed", cavern.seed());
        tag.putString("Fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
        tag.putBoolean("Seabed", seabed);
        tag.putLongArray("Lava", lava.toLongArray());
    }

    @Override
    public void postProcess(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkGenerator generator,
            RandomSource random,
            BoundingBox box,
            ChunkPos chunkPos,
            BlockPos pivot
    ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int x0 = Math.max(box.minX(), boundingBox.minX());
        int x1 = Math.min(box.maxX(), boundingBox.maxX());
        int z0 = Math.max(box.minZ(), boundingBox.minZ());
        int z1 = Math.min(box.maxZ(), boundingBox.maxZ());
        int bottom = floorY - LairCavern.FOUNDATION;
        int surface = surface(generator);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int dx = x - centerX;
                int dz = z - centerZ;
                int roof = roof(level, x, z);
                if (cavern.inside(dx, dz)) {
                    int ground = floorY + cavern.floor(dx, dz);
                    int top = floorY + cavern.ceiling(dx, dz);
                    for (int y = bottom; y < ground; y++) {
                        BlockState state = level.getBlockState(pos.set(x, y, z));
                        if (y == ground - 1 || !state.isSolidRender() || state.getBlock() instanceof FallingBlock) {
                            level.setBlock(pos, rock(y), 2);
                        }
                    }
                    for (int y = ground; y < top; y++) {
                        BlockState open = open(y, surface);
                        if (!level.getBlockState(pos.set(x, y, z)).equals(open)) {
                            level.setBlock(pos, open, 2);
                        }
                    }
                    for (int y = top; y <= Math.min(floorY + cavern.shellTop(dx, dz), roof); y++) {
                        plug(level, pos.set(x, y, z));
                    }
                } else if (cavern.outsideDistance(dx, dz) <= LairCavern.SHELL) {
                    int top = Math.min(floorY + cavern.top(), roof);
                    for (int y = bottom; y <= top; y++) {
                        plug(level, pos.set(x, y, z));
                    }
                }
            }
        }
        sweepSpill(level, pos, chunkPos, bottom, surface);
    }

    private int roof(WorldGenLevel level, int x, int z) {
        return seabed ? level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 : Integer.MAX_VALUE;
    }

    private int surface(ChunkGenerator generator) {
        return seabed ? generator.getSeaLevel() : Integer.MAX_VALUE;
    }

    private BlockState open(int y, int surface) {
        if (y >= surface) {
            return Blocks.AIR.defaultBlockState();
        }
        return fluid == Fluids.EMPTY ? Blocks.CAVE_AIR.defaultBlockState() : fluid.defaultFluidState().createLegacyBlock();
    }

    private void sweepSpill(WorldGenLevel level, BlockPos.MutableBlockPos pos, ChunkPos chunk, int bottom, int surface) {
        int x0 = Math.max(chunk.getMinBlockX() - SPILL, boundingBox.minX());
        int x1 = Math.min(chunk.getMaxBlockX() + SPILL, boundingBox.maxX());
        int z0 = Math.max(chunk.getMinBlockZ() - SPILL, boundingBox.minZ());
        int z1 = Math.min(chunk.getMaxBlockZ() + SPILL, boundingBox.maxZ());
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (chunk.x() == SectionPos.blockToSectionCoord(x) && chunk.z() == SectionPos.blockToSectionCoord(z)) {
                    continue;
                }
                int dx = x - centerX;
                int dz = z - centerZ;
                int roof = roof(level, x, z);
                if (cavern.inside(dx, dz)) {
                    int ground = floorY + cavern.floor(dx, dz);
                    int top = floorY + cavern.ceiling(dx, dz);
                    for (int y = bottom; y <= Math.min(floorY + cavern.shellTop(dx, dz), roof); y++) {
                        BlockState state = level.getBlockState(pos.set(x, y, z));
                        BlockState open = open(y, surface);
                        if (state.getBlock() instanceof LiquidBlock && !state.equals(open) && !lava.contains(pos.asLong())) {
                            level.setBlock(pos, y >= ground && y < top ? open : rock(y), 2);
                        }
                    }
                } else if (cavern.outsideDistance(dx, dz) <= LairCavern.SHELL) {
                    int top = Math.min(floorY + cavern.top(), roof);
                    for (int y = bottom; y <= top; y++) {
                        if (level.getBlockState(pos.set(x, y, z)).getBlock() instanceof LiquidBlock) {
                            level.setBlock(pos, rock(y), 2);
                        }
                    }
                }
            }
        }
    }

    private void plug(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.isSolidRender() || state.getBlock() instanceof FallingBlock) {
            level.setBlock(pos, rock(pos.getY()), 2);
        }
    }

    private static BlockState rock(int y) {
        return y < 0 ? DEEPSLATE : STONE;
    }
}
