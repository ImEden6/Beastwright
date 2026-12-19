package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static com.mervyn.beastwright.gametest.HouseGameTests.inside;
import static com.mervyn.beastwright.gametest.HouseGameTests.near;
import static com.mervyn.beastwright.gametest.HouseGameTests.useDoor;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.TameGameTests.bind;
import static com.mervyn.beastwright.gametest.TameGameTests.move;
import static com.mervyn.beastwright.gametest.TameGameTests.survivor;

public class WalkInGameTests {

    private static final BlockPos BOSS = new BlockPos(4, 2, 4);

    // Where to stand and what to look at, measured from the boss's middle towards the side the door is on
    private record Aim(double from, double stand, double up, double out) {
    }

    private static final Aim ORBWEAVER_LADDER = new Aim(3.5, 0.0, 2.5, 1.75);
    private static final Aim ORBWEAVER_LEAF = new Aim(2.8, 0.0, 5.4, 1.65);
    private static final Aim ORBWEAVER_UNDER_BELLY = new Aim(0.5, 0.0, 5.4, 1.65);
    private static final Aim ORBWEAVER_ON_CROWN = new Aim(1.0, 10.0, 5.4, 1.65);

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        return List.of(
                test("walk_in_orbweaver_in_and_out", 100, helper -> inAndOut(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_leaves_where_the_boss_has_got_to", 100, helper -> bossMoved(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_leaves_where_the_boss_was_folded", 100, helper -> folded(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_settles_solid", 200, WalkInGameTests::orbweaverSettles),
                test("walk_in_orbweaver_door_is_in_reach", 100, helper -> reach(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER, ORBWEAVER_LEAF)),
                test("walk_in_orbweaver_door_only_opens_from_outside", 100, helper -> fromOutside(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_UNDER_BELLY, ORBWEAVER_ON_CROWN)),
                test("walk_in_orbweaver_room_is_roofed", 100, helper -> roofed(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER))
        );
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return TameGameTests.test(name, ticks, helper -> {
            HouseGameTests.addRooms(helper.getLevel().getServer());
            body.accept(helper);
        });
    }

    private static LairKeeper tamed(GameTestHelper helper, EntityType<? extends LairKeeper> type, ServerPlayer owner) {
        LairKeeper boss = helper.spawnWithNoFreeWill(type, BOSS);
        bind(helper, boss, owner);
        return boss;
    }

    private static void aim(ServerPlayer player, LairKeeper boss, Aim aim, float yaw) {
        Vec3 out = Vec3.directionFromRotation(0.0f, yaw);
        Vec3 at = boss.position().add(out.scale(aim.from()));
        player.moveTo(at.x, at.y + aim.stand(), at.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, boss.position().add(out.scale(aim.out())).add(0.0, aim.up(), 0.0));
    }

    private static void knock(ServerPlayer player, LairKeeper boss, Aim door, float yaw) {
        aim(player, boss, door, yaw);
        player.interactOn(boss, InteractionHand.MAIN_HAND);
    }

    private static void enter(GameTestHelper helper, ServerPlayer player, LairKeeper boss, Aim door) {
        knock(player, boss, door, boss.doorYaw());
        helper.assertTrue(inside(player), "the door didn't let the player in, still in " + player.level().dimension().location());
    }

    private static List<BossPart> parts(GameTestHelper helper, LairKeeper boss) {
        return helper.getLevel().getEntitiesOfClass(BossPart.class, boss.getBoundingBox().inflate(8.0), p -> p.boss() == boss);
    }

    private static void inAndOut(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    boss.setStaying(true);
                    enter(helper, owner, boss, door);
                    ServerLevel rooms = owner.serverLevel();
                    helper.assertTrue(rooms.noCollision(owner), "arrived inside a block");
                    helper.assertTrue(rooms.getBlockState(owner.blockPosition().below()).isSolid(), "nothing under the player");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), 6.0);
                    double reach = owner.entityInteractionRange();
                    helper.assertTrue(boss.getBoundingBox().distanceToSqr(owner.getEyePosition()) <= reach * reach, "came out out of reach at " + owner.position());
                    List<BossPart> parts = parts(helper, boss);
                    helper.assertFalse(parts.isEmpty(), "boss has no parts");
                    helper.assertTrue(parts.stream().noneMatch(p -> p.getBoundingBox().intersects(owner.getBoundingBox())), "came out inside the boss");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void bossMoved(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, door);
                    move(helper, boss, 4.5, 2.0, 24.5);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), 6.0);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void folded(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, door);
                    Vec3 at = boss.position();
                    TamedBosses.get(owner.server).fold(boss);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), at, 6.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void orbweaverSettles(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawn(BWEntities.CUPOLA_ORBWEAVER.get(), BOSS);
        bind(helper, boss, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 0));
        Vec3[] at = new Vec3[2];
        float[] yaw = new float[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(BossPart::canBeCollidedWith), "solid while it follows");
                    boss.setStaying(true);
                    move(helper, boss, 4.5, 4.0, 4.5);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(boss.onGround() && boss.getY() < helper.absoluteVec(new Vec3(0, 2.1, 0)).y, "it hangs at " + helper.relativeVec(boss.position()).y);
                    at[0] = boss.position();
                    yaw[0] = boss.yBodyRot;

                    BossPart deck = parts(helper, boss).stream().filter(p -> p.shape().name().equals("deck")).findFirst().orElseThrow();
                    pig.setNoGravity(true);
                    pig.moveTo(at[0].x, at[0].y + 4.0, at[0].z - 3.5);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, 3.5));
                    AABB body = pig.getBoundingBox();
                    helper.assertTrue(!body.intersects(deck.getBoundingBox()) && pig.getZ() < at[0].z - 1.5, "walked into the deck, got to " + pig.position().subtract(at[0]));

                    pig.setNoGravity(false);
                    pig.moveTo(at[0].x, at[0].y, at[0].z - 3.5);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, 3.5));
                    helper.assertTrue(Math.abs(pig.getZ() - at[0].z) < 0.1, "couldn't walk under the belly, stopped at " + pig.position().subtract(at[0]));
                    pig.moveTo(at[0].x + 0.8, at[0].y, at[0].z);
                    at[1] = pig.position();

                    boss.push(1.5, 0.0, 1.5);
                    boss.knockback(4.0, 1.0, 1.0);
                })
                .thenExecuteAfter(60, () -> {
                    double moved = boss.position().subtract(at[0]).horizontalDistance();
                    helper.assertTrue(moved < 0.01, "settled boss moved " + moved);
                    helper.assertTrue(boss.yBodyRot == yaw[0], "settled boss turned from " + yaw[0] + " to " + boss.yBodyRot);
                    double shoved = pig.position().subtract(at[1]).horizontalDistance();
                    helper.assertTrue(shoved < 0.1, "shoved " + shoved + " out from under the belly");
                    boss.setStaying(false);
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(BossPart::canBeCollidedWith), "still solid after it was told to follow");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void reach(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim ladder, Aim leaf) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> boss.setStaying(true))
                .thenExecuteAfter(5, () -> {
                    knock(owner, boss, ladder, boss.doorYaw() + 180.0f);
                    helper.assertFalse(inside(owner), "the front of the boss opened the door");
                    boss.setStaying(true);
                    for (Aim door : List.of(ladder, leaf)) {
                        aim(owner, boss, door, boss.doorYaw());
                        Entity hit = firstHit(helper, owner, boss);
                        helper.assertTrue(hit != null, "can't reach " + door + " from the ground");
                        owner.interactOn(hit, InteractionHand.MAIN_HAND);
                        helper.assertTrue(inside(owner), door + " didn't let the player in");
                        useDoor(helper, owner);
                    }
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    @Nullable
    private static Entity firstHit(GameTestHelper helper, ServerPlayer player, LairKeeper boss) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(player.entityInteractionRange()));
        Entity first = null;
        double nearest = Double.MAX_VALUE;
        List<Entity> bodies = new ArrayList<>(parts(helper, boss));
        bodies.add(boss);
        for (Entity body : bodies) {
            Vec3 hit = body.getBoundingBox().clip(eye, end).orElse(null);
            if (hit != null && hit.distanceToSqr(eye) < nearest) {
                first = body;
                nearest = hit.distanceToSqr(eye);
            }
        }
        return first;
    }

    private static void fromOutside(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim under, Aim above) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> boss.setStaying(true))
                .thenExecuteAfter(5, () -> {
                    owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    knock(owner, boss, under, boss.doorYaw());
                    helper.assertFalse(inside(owner), "opened from under the belly");
                    boss.setStaying(true);

                    knock(owner, boss, above, boss.doorYaw());
                    helper.assertFalse(inside(owner), "opened from the top of the crown");
                    boss.setStaying(true);

                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void roofed(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        Vec3[] in = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, door);
                    in[0] = owner.position();
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(inside(owner) && owner.position().equals(in[0]), "moved while standing inside");
                    ServerLevel rooms = owner.serverLevel();
                    Deque<BlockPos> open = new ArrayDeque<>(List.of(owner.blockPosition()));
                    Set<BlockPos> seen = new HashSet<>(open);
                    while (!open.isEmpty()) {
                        BlockPos pos = open.pop();
                        helper.assertTrue(pos.getY() >= Interiors.origin(0).getY()
                                && rooms.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY(), "no roof over " + pos);
                        for (Direction side : Direction.values()) {
                            BlockPos next = pos.relative(side);
                            if (rooms.getBlockState(next).getCollisionShape(rooms, next).isEmpty() && seen.add(next)) {
                                open.push(next);
                            }
                        }
                    }
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }
}
