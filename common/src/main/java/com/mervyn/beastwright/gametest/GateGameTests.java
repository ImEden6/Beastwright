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

    private record LairGate(String structure, String template, BoundingBox opening, BlockPos outerLever, BlockPos innerLever, BlockPos wheel, BlockPos pulley) {
    }

    private static final List<LairGate> GATES = List.of(
            new LairGate("pneumatic_wyvern", "pumpworks_mooring", new BoundingBox(29, 2, 73, 35, 5, 73),
                    new BlockPos(36, 3, 76), new BlockPos(37, 3, 70), new BlockPos(39, 5, 72), new BlockPos(32, 16, 73)),
            new LairGate("stained_glass_moth", "glass_chapel", new BoundingBox(16, 2, 40, 22, 9, 40),
                    new BlockPos(23, 3, 42), new BlockPos(24, 3, 37), new BlockPos(25, -4, 37), new BlockPos(23, 11, 40)),
            new LairGate("conservatory_stag", "conservatory_ruin", new BoundingBox(21, 2, 59, 29, 11, 59),
                    new BlockPos(30, 3, 66), new BlockPos(31, 3, 57), new BlockPos(32, -4, 63), new BlockPos(30, 13, 59)),
            new LairGate("opera_house", "opera_house", new BoundingBox(24, 2, 52, 28, 6, 52),
                    new BlockPos(30, 3, 56), new BlockPos(30, 3, 50), new BlockPos(31, -4, 52), new BlockPos(29, 8, 52))
    );
    private static final int TRAVEL = 200;
    private static final int SETTLE = 40;
    private static final int APART = 1600;
    private static final int CELLAR_ROOM = 8;
    private static final int WALKWAY_HEIGHT = 3;
    private static final ResourceLocation CONTRAPTION = new ResourceLocation("create", "stationary_contraption");

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        boolean create = Services.PLATFORM.isModLoaded("create");
        List<TestFunction> tests = new ArrayList<>();
        for (LairGate lair : GATES) {
            for (Rotation rotation : Rotation.values()) {
                String name = lair.template() + "_gate_" + rotation.getSerializedName() + (create ? "_moves" : "_is_open_without_create");
                tests.add(new TestFunction(Constants.MOD_ID, Constants.MOD_ID + "." + name, LairGameTests.FLOOR, 2400, 0, true,
                        helper -> new Gate(helper, lair, rotation).run(create)));
            }
        }
        return PickedTests.of(tests);
    }

    private record Gate(GameTestHelper helper, ServerLevel level, LairGate lair, Rotation rotation, BlockPos origin, List<ChunkPos> chunks) {

        Gate(GameTestHelper helper, LairGate lair, Rotation rotation) {
            this(helper, helper.getLevel(), lair, rotation,
                    helper.absolutePos(BlockPos.ZERO).offset(-APART * (rotation.ordinal() + 1), 0, -APART * (GATES.indexOf(lair) + 3)), new ArrayList<>());
        }

        void run(boolean create) {
            level.getChunk(origin);
            BlockPos corner = origin.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX(), origin.getZ()) + CELLAR_ROOM);
            List<PoolElementStructurePiece> pieces = pieces(corner);
            helper.assertTrue(pieces.size() == (create ? 2 : 1), lair.template() + " turned " + rotation + " has " + pieces.size() + " pieces");
            BoundingBox box = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
            ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())), new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunks::add);
            force(true);
            for (ChunkPos c : chunks) {
                BoundingBox slice = new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ());
                pieces.forEach(p -> p.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), slice, c, origin));
            }
            if (!create) {
                BoundingBox rows = rows(WALKWAY_HEIGHT);
                BoundingBox walkway = new BoundingBox(rows.minX() + 1, rows.minY(), rows.minZ(), rows.maxX() - 1, rows.maxY(), rows.maxZ());
                helper.assertTrue(filled(corner, walkway) == 0, lair.template() + " should be open without create: " + state(corner));
                force(false);
                helper.succeed();
                return;
            }
            BoundingBox parts = pieces.get(pieces.size() - 1).getBoundingBox().inflatedBy(1);
            long water = water(parts);
            long gate = filled(corner, lair.opening());
            assertInReach(corner, lair.outerLever());
            assertInReach(corner, lair.innerLever());
            helper.startSequence()
                    .thenWaitUntil(() -> assertRunning(corner, "after generating"))
                    .thenExecute(() -> {
                        assertShut(corner, gate, "after generating");
                        pull(corner, lair.outerLever());
                    })
                    .thenExecuteAfter(TRAVEL / 3, () -> helper.assertTrue(!contraptions(corner).isEmpty(), "gate isn't moving as a contraption: " + state(corner)))
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertOpen(corner, "after the outer lever");
                        pull(corner, lair.innerLever());
                    })
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertShut(corner, gate, "after the inner lever");
                        pull(corner, lair.innerLever());
                    })
                    .thenExecuteAfter(TRAVEL / 3, () -> pull(corner, lair.outerLever()))
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertShut(corner, gate, "after turning back half way");
                        pull(corner, lair.outerLever());
                    })
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertOpen(corner, "after the last pull");
                        helper.assertTrue(water(parts) == water, lair.template() + " leaked, had " + water + " water and now " + water(parts));
                        force(false);
                    })
                    .thenWaitUntil(() -> helper.assertTrue(chunks.stream().noneMatch(c -> level.getChunkSource().hasChunk(c.x, c.z)), "chunks around the gate didn't unload"))
                    .thenExecute(() -> force(true))
                    .thenWaitUntil(() -> assertRunning(corner, "after reloading"))
                    .thenExecuteAfter(SETTLE, () -> {
                        assertOpen(corner, "after reloading");
                        pull(corner, lair.innerLever());
                    })
                    .thenExecuteAfter(TRAVEL, () -> {
                        assertShut(corner, gate, "after reloading");
                        Constants.LOG.info("gate works: {}", state(corner));
                        force(false);
                    })
                    .thenSucceed();
        }

        private List<PoolElementStructurePiece> pieces(BlockPos corner) {
            ResourceLocation pool = new ResourceLocation(Constants.MOD_ID, "lair/" + lair.template());
            ResourceLocation id = new ResourceLocation(Constants.MOD_ID, "lair/" + lair.structure());
            StructurePoolElement element = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL).get(pool).getRandomTemplate(level.getRandom());
            SurfaceLairStructure structure = (SurfaceLairStructure) level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id);
            return structure.pieces(level.getStructureManager(), element, corner, rotation);
        }

        private BlockPos at(BlockPos corner, BlockPos local) {
            return corner.offset(StructureTemplate.transform(local, Mirror.NONE, rotation, BlockPos.ZERO));
        }

        private void pull(BlockPos corner, BlockPos local) {
            BlockPos pos = at(corner, local);
            helper.assertTrue(level.getBlockState(pos).getBlock() instanceof LeverBlock, "no lever at " + pos + ": " + level.getBlockState(pos));
            ((LeverBlock) level.getBlockState(pos).getBlock()).pull(level.getBlockState(pos), level, pos);
        }

        private void assertInReach(BlockPos corner, BlockPos lever) {
            BlockPos under = at(corner, lever.below());
            BlockPos floor = under.below();
            helper.assertTrue(level.getBlockState(under).isAir() && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty(),
                    lair.template() + "'s lever at " + lever + " should have one free block between it and the floor, has "
                            + level.getBlockState(under) + " over " + level.getBlockState(floor));
        }

        private float speed(BlockPos corner, BlockPos local) {
            BlockEntity part = level.getBlockEntity(at(corner, local));
            return part == null ? 0 : part.saveWithoutMetadata().getFloat("Speed");
        }

        private List<Entity> contraptions(BlockPos corner) {
            AABB around = AABB.of(BoundingBox.fromCorners(
                    at(corner, new BlockPos(lair.opening().minX(), lair.opening().minY(), lair.pulley().getZ())),
                    at(corner, new BlockPos(lair.opening().maxX(), lair.pulley().getY(), lair.pulley().getZ()))).inflatedBy(1));
            return level.getEntities((Entity) null, around, e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).equals(CONTRAPTION));
        }

        private long filled(BlockPos corner, BoundingBox box) {
            return BlockPos.betweenClosedStream(box).filter(p -> !level.getBlockState(at(corner, p)).isAir()).count();
        }

        private long water(BoundingBox box) {
            return BlockPos.betweenClosedStream(box).filter(p -> !level.getFluidState(p).isEmpty()).count();
        }

        private void assertRunning(BlockPos corner, String when) {
            helper.assertTrue(chunks.stream().allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunks around the gate aren't ticking " + when);
            helper.assertTrue(speed(corner, lair.wheel()) != 0 && speed(corner, lair.pulley()) != 0, "gate has no power " + when + ": " + state(corner));
        }

        private void assertOpen(BlockPos corner, String when) {
            helper.assertTrue(filled(corner, lair.opening()) == 0 && contraptions(corner).isEmpty(), "gate should be open " + when + ": " + state(corner));
        }

        private void assertShut(BlockPos corner, long gate, String when) {
            BoundingBox sill = rows(1);
            helper.assertTrue(filled(corner, sill) == sill.getXSpan() && filled(corner, lair.opening()) == gate && contraptions(corner).isEmpty(),
                    "gate should be shut " + when + " with " + gate + " blocks: " + state(corner));
        }

        private BoundingBox rows(int height) {
            BoundingBox opening = lair.opening();
            return new BoundingBox(opening.minX(), opening.minY(), opening.minZ(), opening.maxX(), opening.minY() + height - 1, opening.maxZ());
        }

        private String state(BlockPos corner) {
            String column = BlockPos.betweenClosedStream(BoundingBox.fromCorners(lair.pulley().atY(lair.opening().minY()), lair.pulley()))
                    .map(p -> BuiltInRegistries.BLOCK.getKey(level.getBlockState(at(corner, p)).getBlock()).getPath()).collect(Collectors.joining(" "));
            return lair.template() + " turned " + rotation + ", " + filled(corner, lair.opening()) + " blocks in the way, contraptions " + contraptions(corner)
                    + ", wheel " + speed(corner, lair.wheel()) + ", pulley " + speed(corner, lair.pulley()) + ", column " + column;
        }

        private void force(boolean loaded) {
            chunks.forEach(c -> level.setChunkForced(c.x, c.z, loaded));
        }
    }
}
