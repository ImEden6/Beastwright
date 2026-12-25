package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.worldgen.SurfaceLairStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class GateGameTests {

    private static final BoundingBox OPENING = new BoundingBox(29, 2, 73, 35, 5, 73);
    private static final BlockPos OUTER_LEVER = new BlockPos(35, 4, 74);
    private static final BlockPos INNER_LEVER = new BlockPos(35, 4, 72);
    private static final BlockPos WHEEL = new BlockPos(39, 5, 72);
    private static final BlockPos PULLEY = new BlockPos(32, 16, 73);
    private static final int SPIN_UP = 100;
    private static final int TRAVEL = 180;
    private static final int APART = 1600;

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        boolean create = Services.PLATFORM.isModLoaded("create");
        List<TestFunction> tests = new ArrayList<>();
        for (Rotation rotation : Rotation.values()) {
            String name = "pumpworks_gate_" + rotation.getSerializedName() + (create ? "_moves" : "_is_open_without_create");
            tests.add(new TestFunction(Constants.MOD_ID, Constants.MOD_ID + "." + name, LairGameTests.FLOOR, 1400, 0, true,
                    helper -> new Gate(helper, rotation).run(create)));
        }
        return tests;
    }

    private record Gate(GameTestHelper helper, ServerLevel level, Rotation rotation, BlockPos origin, List<ChunkPos> chunks) {

        Gate(GameTestHelper helper, Rotation rotation) {
            this(helper, helper.getLevel(), rotation, helper.absolutePos(BlockPos.ZERO).offset(-APART * (rotation.ordinal() + 1), 0, -APART * 3), new ArrayList<>());
        }

        void run(boolean create) {
            level.getChunk(origin);
            BlockPos corner = origin.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX(), origin.getZ()));
            List<PoolElementStructurePiece> pieces = pieces(corner);
            helper.assertTrue(pieces.size() == (create ? 2 : 1), "gate turned " + rotation + " has " + pieces.size() + " pieces");
            BoundingBox box = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
            ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())), new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunks::add);
            chunks.forEach(c -> level.setChunkForced(c.x, c.z, true));
            for (ChunkPos c : chunks) {
                BoundingBox slice = new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ());
                pieces.forEach(p -> p.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), slice, c, origin));
            }
            if (!create) {
                assertOpen(corner, "without create");
                release();
                helper.succeed();
                return;
            }
            helper.startSequence()
                    .thenExecuteAfter(SPIN_UP, () -> {
                        assertShut(corner, "after generating");
                        helper.assertTrue(speed(corner, WHEEL) != 0 && speed(corner, PULLEY) != 0, "gate has no power: " + state(corner));
                        pull(corner, OUTER_LEVER);
                    })
                    .thenExecuteAfter(TRAVEL / 3, () -> helper.assertTrue(!contraptions(corner).isEmpty(), "gate isn't moving as a contraption: " + state(corner)))
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertOpen(corner, "after the outer lever");
                        pull(corner, INNER_LEVER);
                    })
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertShut(corner, "after the inner lever");
                        pull(corner, INNER_LEVER);
                    })
                    .thenExecuteAfter(TRAVEL / 3, () -> pull(corner, OUTER_LEVER))
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertShut(corner, "after turning back half way");
                        pull(corner, OUTER_LEVER);
                    })
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertOpen(corner, "after the last pull");
                        Constants.LOG.info("pumpworks gate turned {}: {}", rotation, state(corner));
                        release();
                    })
                    .thenSucceed();
        }

        private List<PoolElementStructurePiece> pieces(BlockPos corner) {
            ResourceLocation pool = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/pumpworks_mooring");
            ResourceLocation lair = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/pneumatic_wyvern");
            StructurePoolElement element = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL).get(pool).getRandomTemplate(level.getRandom());
            SurfaceLairStructure structure = (SurfaceLairStructure) level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(lair);
            return structure.pieces(level.getStructureManager(), element, corner, rotation);
        }

        private BlockPos at(BlockPos corner, BlockPos local) {
            return corner.offset(StructureTemplate.transform(local, Mirror.NONE, rotation, BlockPos.ZERO));
        }

        private void pull(BlockPos corner, BlockPos local) {
            BlockPos pos = at(corner, local);
            helper.assertTrue(level.getBlockState(pos).getBlock() instanceof LeverBlock, "no lever at " + pos + ": " + level.getBlockState(pos));
            ((LeverBlock) level.getBlockState(pos).getBlock()).pull(level.getBlockState(pos), level, pos, null);
        }

        private float speed(BlockPos corner, BlockPos local) {
            BlockEntity part = level.getBlockEntity(at(corner, local));
            return part == null ? 0 : part.saveWithoutMetadata(level.registryAccess()).getFloat("Speed");
        }

        private List<Entity> contraptions(BlockPos corner) {
            AABB around = AABB.of(BoundingBox.fromCorners(at(corner, new BlockPos(28, 1, 72)), at(corner, new BlockPos(36, 16, 74))));
            return level.getEntities((Entity) null, around, e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("create"));
        }

        private long filled(BlockPos corner) {
            return BlockPos.betweenClosedStream(OPENING).filter(p -> !level.getBlockState(at(corner, p)).isAir()).count();
        }

        private void assertOpen(BlockPos corner, String when) {
            helper.assertTrue(filled(corner) == 0 && contraptions(corner).isEmpty(), "gate should be open " + when + ": " + state(corner));
        }

        private void assertShut(BlockPos corner, String when) {
            int cells = OPENING.getXSpan() * OPENING.getYSpan() * OPENING.getZSpan();
            helper.assertTrue(filled(corner) == cells && contraptions(corner).isEmpty(), "gate should be shut " + when + ": " + state(corner));
        }

        private String state(BlockPos corner) {
            String column = BlockPos.betweenClosedStream(new BoundingBox(32, 2, 73, 32, 16, 73))
                    .map(p -> BuiltInRegistries.BLOCK.getKey(level.getBlockState(at(corner, p)).getBlock()).getPath()).collect(Collectors.joining(" "));
            return "turned " + rotation + ", " + filled(corner) + " blocks in the way, contraptions " + contraptions(corner)
                    + ", wheel " + speed(corner, WHEEL) + ", pulley " + speed(corner, PULLEY) + ", column " + column;
        }

        private void release() {
            chunks.forEach(c -> level.setChunkForced(c.x, c.z, false));
        }
    }
}
