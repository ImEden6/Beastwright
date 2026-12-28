package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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

import static com.mervyn.beastwright.gametest.HitboxGameTests.part;
import static com.mervyn.beastwright.gametest.HouseGameTests.door;
import static com.mervyn.beastwright.gametest.HouseGameTests.inside;
import static com.mervyn.beastwright.gametest.HouseGameTests.near;
import static com.mervyn.beastwright.gametest.HouseGameTests.useDoor;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.TameGameTests.bind;
import static com.mervyn.beastwright.gametest.TameGameTests.loaded;
import static com.mervyn.beastwright.gametest.TameGameTests.move;
import static com.mervyn.beastwright.gametest.TameGameTests.platform;
import static com.mervyn.beastwright.gametest.TameGameTests.reread;
import static com.mervyn.beastwright.gametest.TameGameTests.saved;
import static com.mervyn.beastwright.gametest.TameGameTests.survivor;

public class WalkInGameTests {

    private static final BlockPos BOSS = new BlockPos(4, 2, 4);

    // Where to stand and what to look at, measured from the boss's middle towards the side the door is on.
    // Aside is how far to stand off that line
    private record Aim(double from, double stand, double up, double out, double aside) {
        Aim(double from, double stand, double up, double out) {
            this(from, stand, up, out, 0.0);
        }
    }

    private static final Aim ORBWEAVER_LADDER = new Aim(3.5, 0.0, 2.5, 1.75);
    private static final Aim ORBWEAVER_LEAF = new Aim(2.8, 0.0, 5.4, 1.65);
    private static final Aim ORBWEAVER_UNDER_BELLY = new Aim(0.5, 0.0, 5.4, 1.65);
    private static final Aim ORBWEAVER_ON_CROWN = new Aim(1.0, 10.0, 5.4, 1.65);

    private static final Aim MEDUSA_LADDER = new Aim(5.0, 0.0, 2.5, 3.35);
    private static final Aim MEDUSA_UNDER_BELL = new Aim(0.0, 0.0, 2.5, 3.35);
    private static final Aim MEDUSA_ON_DOME = new Aim(0.8, 11.7, 7.5, 3.3);
    private static final Aim STAG_FLANK = new Aim(2.9, 0.0, 5.0, 1.2);
    private static final Aim STAG_LYING_FLANK = new Aim(4.0, 0.0, 1.9, 1.4);
    private static final Aim STAG_FORELEGS = new Aim(7.0, 0.0, 1.0, 5.0);
    private static final Aim ANGLER_LADDER = new Aim(7.0, 0.0, 2.5, 5.12);
    private static final Aim ANGLER_HATCH = new Aim(6.9, 5.3, 6.9, 4.6);
    private static final Aim ANGLER_ALONG_HULL = new Aim(4.19, 0.0, 2.5, 5.12, 2.14);
    private static final Aim ANGLER_FURTHER_ALONG = new Aim(4.25, 0.0, 2.5, 5.12, 2.71);
    private static final Aim ANGLER_FROM_BEHIND = new Aim(6.85, 0.0, 2.5, 5.12, -1.1);
    private static final Aim ANGLER_UNDER_BELLY = new Aim(0.0, 0.0, 2.5, 5.12);
    private static final Aim ANGLER_ON_HULL = new Aim(2.0, 10.8, 7.0, 5.1);
    private static final Aim ANGLER_ABOVE_HATCH = new Aim(4.69, 7.8, 6.9, 4.8);
    private static final Aim ANGLER_ON_TAIL = new Aim(4.41, 8.6, 6.9, 4.6, -3.49);

    static Collection<TestFunction> tests() {
        return PickedTests.of(List.of(
                test("walk_in_orbweaver_in_and_out", 100, helper -> inAndOut(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_leaves_where_the_boss_has_got_to", 600, helper -> bossMoved(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_leaves_where_the_boss_was_folded", 100, helper -> folded(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_orbweaver_settles_solid", 200, WalkInGameTests::orbweaverSettles),
                test("walk_in_orbweaver_door_is_in_reach", 100, helper -> reach(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER, ORBWEAVER_LEAF)),
                test("walk_in_orbweaver_door_only_opens_from_outside", 100, helper -> fromOutside(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_UNDER_BELLY, ORBWEAVER_ON_CROWN)),
                test("walk_in_orbweaver_room_is_roofed", 100, helper -> roofed(helper, BWEntities.CUPOLA_ORBWEAVER.get(), ORBWEAVER_LADDER)),
                test("walk_in_medusa_in_and_out", 100, helper -> inAndOut(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER)),
                test("walk_in_medusa_leaves_where_the_boss_has_got_to", 600, helper -> bossMoved(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER)),
                test("walk_in_medusa_leaves_where_the_boss_was_folded", 100, helper -> folded(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER)),
                test("walk_in_medusa_door_is_in_reach", 100, helper -> reach(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER)),
                test("walk_in_medusa_door_only_opens_from_outside", 100, helper -> fromOutside(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_UNDER_BELL, MEDUSA_ON_DOME)),
                test("walk_in_medusa_ladder_comes_with_taming", 100, WalkInGameTests::ladder),
                test("walk_in_medusa_room_is_roofed", 100, helper -> roofed(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER)),
                test("walk_in_medusa_comes_down_to_settle", 300, helper -> comesDown(helper, BWEntities.CHANDELIER_MEDUSA.get(), "bell")),
                test("walk_in_medusa_settles_in_water", 200, helper -> settlesInWater(helper, BWEntities.CHANDELIER_MEDUSA.get())),
                test("walk_in_medusa_holds_still_high_up", 100, helper -> holdsStill(helper, BWEntities.CHANDELIER_MEDUSA.get(), Blocks.AIR)),
                test("walk_in_medusa_wont_sink_into_lava", 200, helper -> overLava(helper, BWEntities.CHANDELIER_MEDUSA.get())),
                test("walk_in_leaves_into_open_water", 100, helper -> openWater(helper, BWEntities.CHANDELIER_MEDUSA.get(), MEDUSA_LADDER, 8.0)),
                test("walk_in_leaves_below_a_hovering_boss", 100, WalkInGameTests::hovering),
                test("walk_in_leaves_onto_the_sea", 100, WalkInGameTests::ontoTheSea),
                test("walk_in_stag_opens_while_it_follows", 200, helper -> stagLetsIn(helper, false, STAG_FLANK)),
                test("walk_in_stag_opens_both_sides_lying_down", 200, helper -> stagLetsIn(helper, true, STAG_LYING_FLANK)),
                test("walk_in_stag_lies_down_and_gets_up", 200, WalkInGameTests::stagLiesDown),
                test("walk_in_stag_room_is_roofed", 100, WalkInGameTests::stagRoofed),
                test("walk_in_angler_in_and_out", 100, helper -> inAndOut(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER)),
                test("walk_in_angler_leaves_where_the_boss_has_got_to", 600, helper -> bossMoved(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER)),
                test("walk_in_angler_leaves_where_the_boss_was_folded", 100, helper -> folded(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER)),
                test("walk_in_angler_door_is_in_reach", 100, helper -> reach(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER, ANGLER_HATCH, ANGLER_ALONG_HULL, ANGLER_FURTHER_ALONG, ANGLER_FROM_BEHIND)),
                test("walk_in_angler_door_only_opens_from_outside", 100, helper -> fromOutside(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_UNDER_BELLY, ANGLER_ON_HULL, ANGLER_ABOVE_HATCH, ANGLER_ON_TAIL)),
                test("walk_in_angler_room_is_roofed", 100, helper -> roofed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER)),
                test("walk_in_angler_comes_down_to_settle", 300, helper -> comesDown(helper, BWEntities.BATHYSPHERE_ANGLER.get(), "hull_front_left")),
                test("walk_in_angler_settles_in_water", 200, helper -> settlesInWater(helper, BWEntities.BATHYSPHERE_ANGLER.get())),
                test("walk_in_angler_holds_still_in_deep_water", 100, helper -> holdsStill(helper, BWEntities.BATHYSPHERE_ANGLER.get(), Blocks.WATER)),
                test("walk_in_angler_wont_sink_into_lava", 200, helper -> overLava(helper, BWEntities.BATHYSPHERE_ANGLER.get())),
                test("walk_in_angler_in_and_out_in_open_water", 100, helper -> openWater(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER, 8.0)),
                test("walk_in_angler_in_and_out_on_the_seabed", 100, helper -> openWater(helper, BWEntities.BATHYSPHERE_ANGLER.get(), ANGLER_LADDER, 3.0)),
                test("walk_in_angler_leaves_into_a_flooded_cave", 100, WalkInGameTests::floodedCave),
                test("walk_in_leaves_beside_a_swimming_holder", 100, WalkInGameTests::swimmingHolder),
                test("walk_in_leaves_where_the_boss_was_unloaded", 100, WalkInGameTests::unloaded),
                test("walk_in_moves_the_player_after_the_click", 100, WalkInGameTests::afterTheClick),
                test("walk_in_exit_distance_survives_a_restart", 40, WalkInGameTests::exitSurvives)
        ));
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
        Vec3 at = boss.position().add(out.scale(aim.from())).add(Vec3.directionFromRotation(0.0f, yaw + 90.0f).scale(aim.aside()));
        player.snapTo(at.x, at.y + aim.stand(), at.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, boss.position().add(out.scale(aim.out())).add(0.0, aim.up(), 0.0));
    }

    private static void knock(ServerPlayer player, LairKeeper boss, Aim door, float yaw) {
        aim(player, boss, door, yaw);
        player.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
    }

    private static void enter(GameTestHelper helper, ServerPlayer player, LairKeeper boss, Aim door) {
        knock(player, boss, door, boss.doorYaw());
        helper.assertTrue(inside(player), "the door didn't let the player in, still in " + player.level().dimension().identifier());
    }

    private static List<BossPart> parts(GameTestHelper helper, LairKeeper boss) {
        return helper.getLevel().getEntitiesOfClass(BossPart.class, boss.getBoundingBox().inflate(8.0), p -> p.boss() == boss);
    }

    private static List<Entity> bodies(GameTestHelper helper, LairKeeper boss) {
        List<Entity> bodies = new ArrayList<>(parts(helper, boss));
        bodies.add(boss);
        return bodies;
    }

    private static void inAndOut(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    boss.setStaying(true);
                    enter(helper, owner, boss, door);
                    ServerLevel rooms = owner.level();
                    helper.assertTrue(rooms.noCollision(owner), "arrived inside a block");
                    helper.assertTrue(rooms.getBlockState(owner.blockPosition().below()).isSolid(), "nothing under the player");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 1.0);
                    double reach = owner.entityInteractionRange();
                    helper.assertTrue(bodies(helper, boss).stream().anyMatch(b -> b.getBoundingBox().distanceToSqr(owner.getEyePosition()) <= reach * reach), "came out out of reach at " + owner.position());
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
                .thenIdle(5)
                .thenWaitUntil(() -> loaded(helper, 4.5, 2.0, 24.5))
                .thenExecute(() -> {
                    enter(helper, owner, boss, door);
                    move(helper, boss, 4.5, 2.0, 24.5);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 1.0);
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
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), at, boss.exitDistance() + 1.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void orbweaverSettles(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawn(BWEntities.CUPOLA_ORBWEAVER.get(), BOSS);
        bind(helper, boss, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(4, 2, 0));
        Vec3[] at = new Vec3[1];
        float[] yaw = new float[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(p -> p.canBeCollidedWith(null)), "solid while it follows");
                    boss.setStaying(true);
                    move(helper, boss, 4.5, 4.0, 4.5);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(boss.onGround() && boss.getY() < helper.absoluteVec(new Vec3(0, 2.1, 0)).y, "it hangs at " + helper.relativeVec(boss.position()).y);
                    at[0] = boss.position();
                    yaw[0] = boss.yBodyRot;

                    BossPart deck = parts(helper, boss).stream().filter(p -> p.shape().name().equals("deck")).findFirst().orElseThrow();
                    pig.setNoGravity(true);
                    pig.snapTo(at[0].x, at[0].y + 4.0, at[0].z - 3.5);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, 3.5));
                    AABB body = pig.getBoundingBox();
                    helper.assertTrue(!body.intersects(deck.getBoundingBox()) && pig.getZ() < at[0].z - 1.5, "walked into the deck, got to " + pig.position().subtract(at[0]));

                    pig.setNoGravity(false);
                    pig.snapTo(at[0].x, at[0].y, at[0].z - 3.5);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, 3.5));
                    helper.assertTrue(Math.abs(pig.getZ() - at[0].z) < 0.1, "couldn't walk under the belly, stopped at " + pig.position().subtract(at[0]));
                    pig.snapTo(at[0].x + 0.8, at[0].y, at[0].z);
                    pig.setDeltaMovement(Vec3.ZERO);

                    boss.push(1.5, 0.0, 1.5);
                    boss.knockback(4.0, 1.0, 1.0, helper.getLevel().damageSources().generic(), 1.0f);
                })
                .thenExecuteAfter(60, () -> {
                    double moved = boss.position().subtract(at[0]).horizontalDistance();
                    helper.assertTrue(moved < 0.01, "settled boss moved " + moved);
                    helper.assertTrue(boss.yBodyRot == yaw[0], "settled boss turned from " + yaw[0] + " to " + boss.yBodyRot);
                    double shoved = shoved(pig);
                    helper.assertTrue(shoved < 0.001, "shoves what's under the belly at " + shoved);
                    boss.setStaying(false);
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(p -> p.canBeCollidedWith(null)), "still solid after it was told to follow");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void stagLetsIn(GameTestHelper helper, boolean lying, Aim flank) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ConservatoryStag stag = (ConservatoryStag) tamed(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        float[] yaw = new float[1];
        GameTestSequence sequence = helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    stag.setStaying(lying);
                    yaw[0] = stag.doorYaw();
                })
                .thenExecuteAfter(45, () -> {
                    knock(owner, stag, STAG_FORELEGS, stag.yBodyRot);
                    helper.assertFalse(stag.flanksOpen(), "opened from the front");
                    stag.setStaying(lying);
                })
                .thenIdle(45);
        for (boolean right : new boolean[]{false, true}) {
            sequence = sequence
                    .thenExecute(() -> {
                        aim(owner, stag, flank, right ? 2.0f * stag.yBodyRot - yaw[0] : yaw[0]);
                        Entity hit = firstHit(helper, owner, stag);
                        helper.assertTrue(hit != null, "can't reach the " + (right ? "right" : "left") + " side");
                        owner.interactOn(hit, InteractionHand.MAIN_HAND, hit.position());
                        helper.assertTrue(stag.flanksOpen() && !inside(owner), "didn't open before letting the player in");
                    })
                    .thenExecuteAfter(25, () -> {
                        helper.assertTrue(inside(owner), "the " + (right ? "right" : "left") + " side didn't let the player in");
                        useDoor(helper, owner);
                        near(helper, owner, helper.getLevel(), stag.position(), stag.exitDistance() + 1.0);
                        double side = Vec3.directionFromRotation(0.0f, stag.yBodyRot + 90.0f).dot(owner.position().subtract(stag.position()));
                        helper.assertTrue(right == side > 0.0, "came out on the other side");
                        helper.assertTrue(parts(helper, stag).stream().noneMatch(p -> p.getBoundingBox().intersects(owner.getBoundingBox())), "came out inside the boss");
                    })
                    .thenExecuteAfter(25, () -> helper.assertFalse(stag.flanksOpen(), "still open"));
        }
        sequence.thenExecute(() -> {
                    leave(helper, owner);
                    stag.discard();
                })
                .thenSucceed();
    }

    private static void stagLiesDown(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper stag = helper.spawn(BWEntities.CONSERVATORY_STAG.get(), BOSS);
        bind(helper, stag, owner);
        Vec3[] at = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(parts(helper, stag).stream().noneMatch(p -> p.canBeCollidedWith(null)), "solid while it follows");
                    stag.setStaying(true);
                    at[0] = stag.position();
                })
                .thenExecuteAfter(45, () -> {
                    helper.assertTrue(stag.getBbHeight() < 4.0f, "still stands " + stag.getBbHeight() + " tall");
                    List<BossPart> parts = parts(helper, stag);
                    helper.assertTrue(parts.stream().allMatch(p -> p.canBeCollidedWith(null)), "not solid lying down");
                    helper.assertTrue(parts.stream().anyMatch(p -> p.shape().name().equals("haunch_left")), "still has its standing parts");
                    move(helper, owner, 4.5, 2.0, 24.5);
                    stag.setStaying(false);
                })
                .thenExecuteAfter(30, () -> {
                    double moved = stag.position().subtract(at[0]).horizontalDistance();
                    helper.assertTrue(moved < 0.01, "walked off before it was up, " + moved);
                    helper.assertTrue(stag.getBbHeight() > 7.0f, "only " + stag.getBbHeight() + " tall once told to follow");
                })
                .thenWaitUntil(() -> helper.assertTrue(stag.position().subtract(at[0]).horizontalDistance() > 1.0, "didn't follow after it got up"))
                .thenExecute(() -> {
                    leave(helper, owner);
                    stag.discard();
                })
                .thenSucceed();
    }

    private static void tank(GameTestHelper helper, int top, Block wall, Block filling) {
        for (int y = 2; y <= top; y++) {
            platform(helper, 0, 11, y, -3, 8, wall);
            if (y > 2) {
                platform(helper, 1, 10, y, -2, 7, filling);
            }
        }
    }

    // A mob without AI never moves, so a shove only shows in its speed
    private static double shoved(Pig pig) {
        return pig.getDeltaMovement().horizontalDistance();
    }

    private static void shove(LairKeeper boss) {
        boss.push(0.5, 0.5, 0.5);
        boss.knockback(4.0, 1.0, 1.0, boss.level().damageSources().generic(), 1.0f);
    }

    private static double height(GameTestHelper helper, LairKeeper boss) {
        return helper.relativeVec(boss.position()).y;
    }

    private static void comesDown(GameTestHelper helper, EntityType<? extends LairKeeper> type, String side) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawn(type, BOSS);
        bind(helper, boss, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(0, 2, 7));
        BlockPos perch = new BlockPos(4, 3, 4);
        helper.setBlock(perch, Blocks.STONE);
        Vec3[] at = new Vec3[1];
        float[] yaw = new float[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(p -> p.canBeCollidedWith(null)), "solid while it follows");
                    boss.setStaying(true);
                    move(helper, boss, 4.5, 7.0, 4.5);
                })
                .thenExecuteAfter(50, () -> {
                    helper.assertTrue(boss.onGround() && Math.abs(height(helper, boss) - 4.0) < 0.01, "didn't come down onto the block, it's at " + height(helper, boss));
                    helper.setBlock(perch, Blocks.AIR);
                })
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(boss.onGround() && Math.abs(height(helper, boss) - 2.0) < 0.01, "didn't sink after the block was dug out, it's at " + height(helper, boss));
                    at[0] = boss.position();
                    yaw[0] = boss.yBodyRot;

                    helper.assertTrue(parts(helper, boss).stream().allMatch(p -> p.canBeCollidedWith(null)), "not solid once settled");
                    BossPart body = part(helper, boss, side);
                    double front = body.getBoundingBox().maxZ;
                    pig.snapTo(body.getX(), body.getY() + 1.0, front + 2.0);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, -3.0));
                    helper.assertTrue(pig.getZ() > front, "went into the " + side + ", got to " + pig.position().subtract(at[0]));

                    pig.snapTo(at[0].x + 0.8, at[0].y, at[0].z);
                    pig.setDeltaMovement(Vec3.ZERO);
                })
                .thenExecuteFor(60, () -> shove(boss))
                .thenExecute(() -> {
                    double moved = boss.position().distanceTo(at[0]);
                    helper.assertTrue(moved < 0.01, "settled boss moved " + moved);
                    helper.assertTrue(boss.yBodyRot == yaw[0], "settled boss turned from " + yaw[0] + " to " + boss.yBodyRot);
                    double shoved = shoved(pig);
                    helper.assertTrue(shoved < 0.001, "shoves what's under it at " + shoved);
                    boss.setStaying(false);
                    helper.assertTrue(parts(helper, boss).stream().noneMatch(p -> p.canBeCollidedWith(null)), "still solid after it was told to follow");
                    pig.discard();
                })
                .thenExecuteFor(20, () -> boss.getMoveControl().setWantedPosition(at[0].x, at[0].y + 6.0, at[0].z, 1.0))
                .thenExecute(() -> {
                    double risen = boss.getY() - at[0].y;
                    helper.assertTrue(risen > 0.5, "can't fly after settling, rose " + risen);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void settlesInWater(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        LairKeeper boss = helper.spawn(type, BOSS);
        bind(helper, boss, owner);
        tank(helper, 12, Blocks.GLASS, Blocks.WATER);
        boss.setStaying(true);
        move(helper, boss, 4.5, 7.0, 4.5);
        Vec3[] at = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(boss.isInWater(), "boss isn't in the water");
                    helper.assertTrue(boss.onGround() && Math.abs(height(helper, boss) - 3.0) < 0.01, "didn't sink to the bottom, it's at " + height(helper, boss));
                    at[0] = boss.position();
                })
                .thenExecuteFor(60, () -> shove(boss))
                .thenExecute(() -> {
                    double moved = boss.position().distanceTo(at[0]);
                    helper.assertTrue(moved < 0.01, "settled boss moved " + moved + " in water");
                    tank(helper, 12, Blocks.AIR, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void ladder(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.CHANDELIER_MEDUSA.get(), BOSS);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(hasLadder(helper, boss), "a wild medusa has her ladder out");
                    bind(helper, boss, owner);
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(hasLadder(helper, boss), "no ladder on a tamed medusa");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static boolean hasLadder(GameTestHelper helper, LairKeeper boss) {
        return HitboxGameTests.parts(helper, boss).stream().anyMatch(part -> part.shape().name().equals("ladder"));
    }

    private static void holdsStill(GameTestHelper helper, EntityType<? extends LairKeeper> type, Block around) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        LairKeeper boss = helper.spawn(type, BOSS);
        bind(helper, boss, owner);
        tank(helper, 17, around == Blocks.AIR ? Blocks.AIR : Blocks.GLASS, around);
        move(helper, boss, 4.5, 12.3, 4.5);
        boss.setStaying(true);
        Vec3 at = boss.position();
        helper.assertTrue(at.y * 4096.0 % 1.0 == 0.0, "clients can't be sent the height " + at.y);
        helper.startSequence()
                .thenExecuteFor(60, () -> shove(boss))
                .thenExecute(() -> {
                    helper.assertTrue(boss.isInWater() == (around == Blocks.WATER), "boss in water: " + boss.isInWater());
                    helper.assertTrue(boss.position().equals(at), "moved " + boss.position().subtract(at) + " with no floor to sink to");
                    tank(helper, 17, Blocks.AIR, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void overLava(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawn(type, BOSS);
        bind(helper, boss, owner);
        platform(helper, 1, 7, 2, 1, 7, Blocks.GLASS);
        platform(helper, 2, 6, 2, 2, 6, Blocks.LAVA);
        move(helper, boss, 4.5, 6.0, 4.5);
        boss.setStaying(true);
        Vec3 at = boss.position();
        helper.startSequence()
                .thenExecuteAfter(30, () -> {
                    platform(helper, 1, 7, 2, 1, 7, Blocks.AIR);
                    helper.assertTrue(boss.position().equals(at), "sank " + (at.y - boss.getY()) + " towards the lava");
                })
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(Math.abs(height(helper, boss) - 2.0) < 0.01, "didn't come down once the lava was gone, it's at " + height(helper, boss));
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void breathes(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(helper.getLevel().getFluidState(player.blockPosition()).is(FluidTags.WATER), "came out dry at " + helper.relativeVec(player.position()));
        helper.assertTrue(player.getAirSupply() == player.getMaxAirSupply(), "came out with " + player.getAirSupply() + " air");
        boolean under = helper.getLevel().getFluidState(BlockPos.containing(player.getEyePosition())).is(FluidTags.WATER);
        helper.assertTrue(player.hasEffect(MobEffects.WATER_BREATHING) == under, "eyes under water: " + under + ", water breathing: " + !under);
    }

    private static void openWater(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door, double height) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    tank(helper, 12, Blocks.GLASS, Blocks.WATER);
                    move(helper, boss, 4.5, height, 4.5);
                    enter(helper, owner, boss, door);
                    owner.setAirSupply(20);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 1.0);
                    breathes(helper, owner);
                    tank(helper, 12, Blocks.AIR, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void hovering(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, BWEntities.CHANDELIER_MEDUSA.get(), owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, MEDUSA_LADDER);
                    platform(helper, 1, 7, 22, 1, 7, Blocks.STONE);
                    move(helper, boss, 4.5, 9.0, 4.5);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position().subtract(0.0, 7.0, 0.0), 7.0);
                    helper.assertFalse(helper.getLevel().noCollision(owner, owner.getBoundingBox().move(0.0, -0.1, 0.0)), "came out in mid air at " + helper.relativeVec(owner.position()));
                    platform(helper, 1, 7, 22, 1, 7, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void ontoTheSea(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        LairKeeper boss = tamed(helper, BWEntities.CHANDELIER_MEDUSA.get(), owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, MEDUSA_LADDER);
                    tank(helper, 12, Blocks.GLASS, Blocks.WATER);
                    move(helper, boss, 4.5, 28.0, 4.5);
                    owner.setAirSupply(20);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position().subtract(0.0, 16.0, 0.0), 2.0);
                    breathes(helper, owner);
                    tank(helper, 12, Blocks.AIR, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void cave(GameTestHelper helper, Block rock, Block filling) {
        for (int y = 3; y <= 13; y++) {
            platform(helper, -4, 12, y, -4, 12, rock);
            if (y > 4 && y < 13) {
                platform(helper, 1, 7, y, 1, 7, filling);
            }
        }
    }

    private static void floodedCave(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, ANGLER_LADDER);
                    cave(helper, Blocks.STONE, Blocks.WATER);
                    move(helper, boss, 4.5, 8.0, 4.5);
                    owner.setAirSupply(20);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), 1.0);
                    breathes(helper, owner);
                    cave(helper, Blocks.AIR, Blocks.AIR);
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void swimmingHolder(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, -1.5, 2.0, -1.5);
        ServerPlayer friend = survivor(helper, -1.5, 2.0, 4.5);
        LairKeeper boss = tamed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ItemStack locket = owner.getMainHandItem().copy();
                    enter(helper, owner, boss, ANGLER_LADDER);
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    friend.getInventory().add(locket);
                    tank(helper, 12, Blocks.GLASS, Blocks.WATER);
                    move(helper, friend, 5.5, 8.0, 2.5);
                    owner.setAirSupply(20);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), friend.position(), 3.0);
                    breathes(helper, owner);
                    tank(helper, 12, Blocks.AIR, Blocks.AIR);
                    leave(helper, friend);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void unloaded(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, ANGLER_LADDER);
                    boss.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                    boss.setPos(helper.absoluteVec(new Vec3(-300.5, 2.0, 4.5)));
                    TamedBosses.get(owner.level().getServer()).seen(boss);
                    helper.assertFalse(helper.getLevel().isLoaded(boss.blockPosition()), "the chunk is loaded already");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 1.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void afterTheClick(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), owner);
        boolean[] stillInside = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss, ANGLER_LADDER);
                    BlockPos door = door(helper, owner);
                    owner.setOnGround(true);
                    helper.assertTrue(owner.mainSupportingBlockPos.isPresent(), "nothing under the player inside");
                    owner.level().getServer().schedule(new TickTask(owner.level().getServer().getTickCount(), () -> {
                        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(door), Direction.UP, door, false);
                        owner.gameMode.useItemOn(owner, owner.level(), owner.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                        stillInside[0] = inside(owner);
                    }));
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(stillInside[0], "the player left before the click was done");
                    helper.assertTrue(owner.mainSupportingBlockPos.isEmpty(), "still standing on " + owner.mainSupportingBlockPos + " from the room");
                    near(helper, owner, helper.getLevel(), boss.position(), boss.exitDistance() + 1.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void exitSurvives(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, BWEntities.BATHYSPHERE_ANGLER.get(), owner);
        TamedBosses bosses = TamedBosses.get(owner.level().getServer());
        double exit = reread(owner.level().getServer(), bosses).boss(boss.getUUID()).exit();
        helper.assertTrue(exit == boss.exitDistance(), "exit distance loaded as " + exit);
        CompoundTag old = saved(owner.level().getServer(), bosses);
        old.getListOrEmpty("bosses").forEach(b -> ((CompoundTag) b).getCompoundOrEmpty("at").remove("exit"));
        double before = reread(owner.level().getServer(), old).boss(boss.getUUID()).exit();
        helper.assertTrue(before == 5.0, "a record from before the exit distance loaded as " + before);
        leave(helper, owner);
        boss.discard();
        helper.succeed();
    }

    private static void reach(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim... doors) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> boss.setStaying(true))
                .thenExecuteAfter(5, () -> {
                    knock(owner, boss, doors[0], boss.doorYaw() + 180.0f);
                    helper.assertFalse(inside(owner), "the front of the boss opened the door");
                    boss.setStaying(true);
                    for (Aim door : doors) {
                        aim(owner, boss, door, boss.doorYaw());
                        Entity hit = firstHit(helper, owner, boss);
                        helper.assertTrue(hit != null, "can't reach " + door);
                        owner.interactOn(hit, InteractionHand.MAIN_HAND, hit.position());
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
        for (Entity body : bodies(helper, boss)) {
            Vec3 hit = body.getBoundingBox().clip(eye, end).orElse(null);
            if (hit != null && hit.distanceToSqr(eye) < nearest) {
                first = body;
                nearest = hit.distanceToSqr(eye);
            }
        }
        return first;
    }

    private static void fromOutside(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim under, Aim... above) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> boss.setStaying(true))
                .thenExecuteAfter(5, () -> {
                    owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    knock(owner, boss, under, boss.doorYaw());
                    helper.assertFalse(inside(owner), "opened from underneath");
                    boss.setStaying(true);

                    for (Aim top : above) {
                        knock(owner, boss, top, boss.doorYaw());
                        helper.assertFalse(inside(owner), "opened from the top at " + top);
                        boss.setStaying(true);
                    }

                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void roofed(GameTestHelper helper, EntityType<? extends LairKeeper> type, Aim door) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        roofed(helper, owner, boss, () -> enter(helper, owner, boss, door));
    }

    private static void stagRoofed(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper stag = tamed(helper, BWEntities.CONSERVATORY_STAG.get(), owner);
        roofed(helper, owner, stag, () -> Interiors.enter(owner, stag));
    }

    private static void roofed(GameTestHelper helper, ServerPlayer owner, LairKeeper boss, Runnable enter) {
        Vec3[] in = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter.run();
                    in[0] = owner.position();
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(inside(owner) && owner.position().equals(in[0]), "moved while standing inside");
                    ServerLevel rooms = owner.level();
                    Deque<BlockPos> open = new ArrayDeque<>(List.of(owner.blockPosition()));
                    Set<BlockPos> seen = new HashSet<>(open);
                    while (!open.isEmpty()) {
                        BlockPos pos = open.pop();
                        helper.assertTrue(pos.getY() >= Interiors.origin(0).getY()
                                && rooms.getChunk(pos).getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) >= pos.getY(), "no roof over " + pos);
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
