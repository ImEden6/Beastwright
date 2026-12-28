package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.block.HouseWheelBlock;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.Course;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.mervyn.beastwright.gametest.HouseGameTests.inside;
import static com.mervyn.beastwright.gametest.HouseGameTests.near;
import static com.mervyn.beastwright.gametest.HouseGameTests.useDoor;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.TameGameTests.bind;
import static com.mervyn.beastwright.gametest.TameGameTests.survivor;

public class TravelGameTests {

    private static final int FAR = 3000;
    private static final int APART = 400;
    private static final Map<String, Supplier<? extends EntityType<? extends LairKeeper>>> HOMES = Map.of(
            "stag", BWEntities.CONSERVATORY_STAG,
            "lighthouse", BWEntities.LIGHTHOUSE_BASTION,
            "orbweaver", BWEntities.CUPOLA_ORBWEAVER,
            "medusa", BWEntities.CHANDELIER_MEDUSA,
            "angler", BWEntities.BATHYSPHERE_ANGLER
    );
    private static final long THREAD_WAIT = TimeUnit.MILLISECONDS.toNanos(2);
    private static int spots;

    static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        HOMES.forEach((name, type) -> {
            tests.add(test("travel_" + name + "_walks_with_nobody_near", 4000, helper -> walks(helper, type.get())));
            tests.add(test("travel_" + name + "_lookout_and_back", 4000, helper -> lookout(helper, type.get())));
        });
        tests.add(test("travel_wanders_close_to_home", 4000, TravelGameTests::wanders));
        tests.add(test("travel_stops_once_everyone_is_out", 4000, TravelGameTests::stops));
        tests.add(test("travel_wheel_turns_and_changes_mode", 4000, TravelGameTests::wheel));
        tests.add(test("travel_jumps_past_a_wall", 4000, TravelGameTests::wall));
        return PickedTests.of(tests);
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return TameGameTests.test(name, ticks, helper -> {
            HouseGameTests.addRooms(helper.getLevel().getServer());
            body.accept(helper);
        });
    }

    private static LairKeeper away(GameTestHelper helper, EntityType<? extends LairKeeper> type, ServerPlayer owner) {
        ServerLevel level = helper.getLevel();
        BlockPos spot = helper.absolutePos(BlockPos.ZERO).offset(-FAR, 0, -FAR - APART * spots++);
        level.setChunkForced(spot.getX() >> 4, spot.getZ() >> 4, true);
        level.getChunk(spot);
        LairKeeper boss = type.create(level, EntitySpawnReason.TRIGGERED);
        boss.snapTo(spot.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, spot.getX(), spot.getZ()), spot.getZ() + 0.5, 0.0f, 0.0f);
        boss.setPersistenceRequired();
        level.addFreshEntity(boss);
        bind(helper, boss, owner);
        Interiors.enter(owner, boss);
        helper.assertTrue(inside(owner), "didn't get in");
        return boss;
    }

    // The test server runs thousands of ticks a second, and all 4000 can be over before a chunk has loaded
    static void letThreadsCatchUp() {
        LockSupport.parkNanos(THREAD_WAIT);
    }

    private static GameTestSequence awake(GameTestHelper helper, LairKeeper boss) {
        ServerLevel level = helper.getLevel();
        return helper.startSequence()
                .thenWaitUntil(() -> {
                    letThreadsCatchUp();
                    helper.assertTrue(TamedBosses.find(boss.getUUID(), helper.getLevel().getServer()) == boss, "its land isn't loaded");
                })
                .thenExecute(() -> level.setChunkForced(boss.chunkPosition().x(), boss.chunkPosition().z(), false));
    }

    private static void walks(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, type, owner);
        Vec3 from = boss.position();
        boss.setStaying(true);
        boss.setHeading(Direction8.EAST);
        awake(helper, boss)
                .thenExecute(() -> boss.setCourse(Course.WALK))
                .thenWaitUntil(() -> {
                    letThreadsCatchUp();
                    helper.assertTrue(boss.getX() - from.x > 40.0, "only got " + (boss.getX() - from.x) + " blocks, " + boss.course() + ", path " + boss.getNavigation().getPath() + ", ticks " + boss.tickCount);
                })
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(boss.getZ() - from.z) < 12.0, "drifted " + (boss.getZ() - from.z) + " blocks aside");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 9.0);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void lookout(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, type, owner);
        awake(helper, boss)
                .thenExecute(() -> {
                    use(helper, owner, BWBlocks.HOUSE_SPYGLASS.get(), 0.0);
                    helper.assertTrue(owner.getVehicle() == boss, "isn't on the lookout, in " + owner.level().dimension().identifier());
                    helper.assertFalse(boss.hasExactlyOnePlayerPassenger(), "logging off would take the boss along");
                    owner.setLastClientInput(new Input(false, false, false, true, false, false, false));
                    boss.setHeading(Direction8.NORTH);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(boss.heading() == Direction8.NORTH_EAST, "steered to " + boss.heading());
                    owner.setLastClientInput(new Input(true, false, false, false, false, false, false));
                })
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(boss.course() == Course.WALK, "didn't set off from the lookout");
                    helper.assertTrue(owner.getVehicle() == boss, "fell off");
                    owner.setLastClientInput(Input.EMPTY);
                    owner.stopRiding();
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(inside(owner), "didn't come back in, at " + owner.position());
                    helper.assertTrue(beside(owner, BWBlocks.HOUSE_SPYGLASS.get()) != null, "came back at " + owner.position() + ", spyglass at " + find(owner, BWBlocks.HOUSE_SPYGLASS.get()));
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void wanders(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        Vec3 from = boss.position();
        double[] furthest = new double[1];
        helper.onEachTick(() -> {
            letThreadsCatchUp();
            furthest[0] = Math.max(furthest[0], boss.position().subtract(from).horizontalDistance());
        });
        awake(helper, boss)
                .thenExecute(() -> boss.setCourse(Course.WANDER))
                .thenExecuteAfter(800, () -> {
                    helper.assertTrue(furthest[0] > 6.0, "only wandered " + furthest[0] + " blocks");
                    helper.assertTrue(furthest[0] < BWConfig.get().wanderDistance() + 4.0, "wandered off " + furthest[0] + " blocks");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void stops(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        awake(helper, boss)
                .thenExecute(() -> boss.setCourse(Course.WALK))
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(boss.course() == Course.WALK, "stopped by itself");
                    useDoor(helper, owner);
                })
                .thenExecuteAfter(100, () -> {
                    helper.assertTrue(boss.course() == Course.STILL, "kept going");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void wheel(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer friend = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        boss.setHeading(Direction8.NORTH);
        awake(helper, boss)
                .thenExecute(() -> {
                    Block wheel = BWBlocks.HOUSE_WHEEL.get();
                    use(helper, owner, wheel, 0.4);
                    helper.assertTrue(boss.heading() == Direction8.NORTH_EAST, "right went to " + boss.heading());
                    use(helper, owner, wheel, -0.4);
                    use(helper, owner, wheel, -0.4);
                    helper.assertTrue(boss.heading() == Direction8.NORTH_WEST, "left went to " + boss.heading());
                    helper.assertTrue(boss.course() == Course.STILL, "turning set it off");
                    use(helper, owner, wheel, 0.0);
                    helper.assertTrue(boss.course() == Course.WANDER, "the middle went to " + boss.course());
                    BlockState state = owner.level().getBlockState(find(owner, wheel));
                    helper.assertTrue(state.getValue(HouseWheelBlock.MODE) == Course.WANDER, "the pointer shows " + state);
                    friend.teleport(new TeleportTransition(owner.level(), owner.position(), Vec3.ZERO, 0.0f, 0.0f, TeleportTransition.DO_NOTHING));
                    use(helper, friend, wheel, 0.0);
                    helper.assertTrue(boss.course() == Course.WANDER, "somebody else steered it");
                    leave(helper, friend);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void wall(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = away(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        Vec3 from = boss.position();
        ServerLevel level = helper.getLevel();
        BlockPos.betweenClosed(BlockPos.containing(from).offset(12, 0, -40), BlockPos.containing(from).offset(12, 9, 40))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        boss.setHeading(Direction8.EAST);
        awake(helper, boss)
                .thenExecute(() -> boss.setCourse(Course.WALK))
                .thenWaitUntil(() -> helper.assertTrue(boss.getX() - from.x > 24.0, "only got " + (boss.getX() - from.x) + " blocks, " + boss.course()))
                .thenExecute(() -> {
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static BlockPos find(ServerPlayer player, Block block) {
        return BlockPos.findClosestMatch(player.blockPosition(), 32, 12, pos -> player.level().getBlockState(pos).is(block)).orElseThrow();
    }

    private static Direction beside(ServerPlayer player, Block block) {
        return Direction.Plane.HORIZONTAL.stream().filter(d -> player.level().getBlockState(player.blockPosition().relative(d)).is(block)).findFirst().orElse(null);
    }

    private static void use(GameTestHelper helper, ServerPlayer player, Block block, double right) {
        BlockPos pos = find(player, block);
        BlockState state = player.level().getBlockState(pos);
        Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(pos));
        Vec3 side = Vec3.directionFromRotation(0.0f, facing.getOpposite().toYRot() + 90.0f);
        state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos).add(side.scale(right)), facing, pos, false));
    }
}
