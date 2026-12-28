package com.mervyn.beastwright.gametest;

import com.google.gson.JsonElement;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.HouseDoorBlock;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.Util;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.mervyn.beastwright.gametest.HitboxGameTests.part;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.TameGameTests.bind;
import static com.mervyn.beastwright.gametest.TameGameTests.loaded;
import static com.mervyn.beastwright.gametest.TameGameTests.move;
import static com.mervyn.beastwright.gametest.TameGameTests.release;
import static com.mervyn.beastwright.gametest.TameGameTests.reread;
import static com.mervyn.beastwright.gametest.TameGameTests.survivor;

public class HouseGameTests {

    private static final BlockPos BOSS = new BlockPos(4, 2, 4);

    static Collection<TestFunction> tests() {
        return PickedTests.of(List.of(
                test("house_in_and_out", 100, HouseGameTests::inAndOut),
                test("house_leaves_where_the_boss_has_got_to", 600, HouseGameTests::bossMoved),
                test("house_leaves_beside_the_locket_holder", 100, HouseGameTests::holderOutside),
                test("house_leaves_where_the_boss_was_folded", 100, HouseGameTests::folded),
                test("house_leaves_into_the_bosss_dimension", 200, HouseGameTests::otherDimension),
                test("house_rooms_are_never_shared", 100, HouseGameTests::roomsApart),
                test("house_room_survives_a_crash", 100, HouseGameTests::crash),
                test("house_only_opens_for_others_when_public", 100, HouseGameTests::openToOthers),
                test("house_keeps_what_you_change", 100, HouseGameTests::keepsChanges),
                test("house_kitchen_has_food_in_it", 100, HouseGameTests::kitchen),
                test("house_settles_solid", 200, HouseGameTests::settles),
                test("house_bed_skips_the_night", 300, HouseGameTests::bed),
                test("house_bed_waits_for_everyone_outside", 300, HouseGameTests::bedWaits),
                test("house_leaves_the_weather_alone", 100, HouseGameTests::weather),
                test("house_ignores_a_small_world_border", 100, HouseGameTests::border),
                test("house_gets_you_off_your_horse", 100, HouseGameTests::riding),
                test("house_never_drops_you_from_the_sky", 200, HouseGameTests::nowhereToStand),
                test("house_fetches_you_off_the_roof", 100, HouseGameTests::roof),
                test("house_can_be_stood_on", 100, HouseGameTests::standing),
                test("house_wont_hold_a_boss", 100, HouseGameTests::noBossInside),
                test("house_opens_from_the_deck", 100, HouseGameTests::fromTheDeck)
        ));
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return TameGameTests.test(name, ticks, helper -> {
            addRooms(helper.getLevel().getServer());
            body.accept(helper);
        });
    }

    // The game test server only creates the dimensions of the flat world preset
    static void addRooms(MinecraftServer server) {
        if (server.getLevel(Interiors.LEVEL) != null) {
            return;
        }
        try (Reader reader = server.getResourceManager().openAsReader(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "dimension/interiors.json"))) {
            JsonElement json = GsonHelper.parse(reader);
            LevelStem stem = LevelStem.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            Field storage = MinecraftServer.class.getDeclaredField("storageSource");
            Field levels = MinecraftServer.class.getDeclaredField("levels");
            storage.setAccessible(true);
            levels.setAccessible(true);
            ServerLevel rooms = new ServerLevel(server, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) storage.get(server),
                    new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), Interiors.LEVEL, stem,
                    false, 0L, List.of(), false);
            rooms.getWorldBorder().setAbsoluteMaxSize(server.getAbsoluteMaxWorldSize());
            server.getPlayerList().addWorldborderListener(rooms);
            ((Map<Object, Object>) levels.get(server)).put(Interiors.LEVEL, rooms);
            for (Method method : MinecraftServer.class.getMethods()) {
                if (method.getName().equals("markWorldsDirty")) {
                    method.invoke(server);
                }
            }
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static LairKeeper lighthouse(GameTestHelper helper, ServerPlayer owner) {
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        bind(helper, boss, owner);
        return boss;
    }

    private static void knock(GameTestHelper helper, ServerPlayer player, LairKeeper boss) {
        Vec3 out = Vec3.directionFromRotation(0.0f, boss.doorYaw());
        Vec3 at = boss.position().add(out.scale(5.0));
        player.snapTo(at.x, at.y, at.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, boss.position().add(out).add(0.0, 2.4, 0.0));
        player.interactOn(part(helper, boss, "ladder"), InteractionHand.MAIN_HAND, part(helper, boss, "ladder").position());
    }

    private static void enter(GameTestHelper helper, ServerPlayer player, LairKeeper boss) {
        knock(helper, player, boss);
        helper.assertTrue(inside(player), "the door didn't let the player in, still in " + player.level().dimension().identifier());
    }

    static boolean inside(ServerPlayer player) {
        return player.level().dimension().equals(Interiors.LEVEL);
    }

    static BlockPos door(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = feet.relative(side);
            if (player.level().getBlockState(pos).is(BWBlocks.HOUSE_DOOR.get())) {
                helper.assertTrue(player.level().getBlockState(pos).getValue(HouseDoorBlock.FACING) == side.getOpposite(), "arrived behind the door");
                return pos;
            }
        }
        helper.fail("no door next to the player at " + feet);
        return feet;
    }

    static void useDoor(GameTestHelper helper, ServerPlayer player) {
        BlockPos door = door(helper, player);
        player.level().getBlockState(door).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(door), Direction.UP, door, false));
    }

    static void near(GameTestHelper helper, ServerPlayer player, Level level, Vec3 spot, double distance) {
        helper.assertTrue(player.level() == level, "came out in " + player.level().dimension().identifier());
        double off = player.position().distanceTo(spot);
        helper.assertTrue(off <= distance, "came out " + off + " blocks away");
        helper.assertTrue(level.noCollision(player), "came out inside something at " + player.position());
    }

    private static void inAndOut(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    ServerLevel rooms = owner.level();
                    helper.assertTrue(rooms.noCollision(owner), "arrived inside a block");
                    helper.assertTrue(rooms.getBlockState(owner.blockPosition().below()).isSolid(), "nothing under the player");
                    helper.assertTrue(rooms.getBiome(owner.blockPosition()).value().getMobSettings().getMobs(MobCategory.MONSTER).isEmpty(), "monsters can spawn inside");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), 6.0);
                    double beside = owner.getX() - boss.getX();
                    helper.assertTrue(beside > 4.0, "came out " + beside + " blocks to the ladder side");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void bossMoved(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenIdle(5)
                .thenWaitUntil(() -> loaded(helper, 4.5, 2.0, 24.5))
                .thenExecute(() -> {
                    enter(helper, owner, boss);
                    move(helper, boss, 4.5, 2.0, 24.5);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), boss.position(), 6.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void holderOutside(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer friend = survivor(helper, 0.5, 2.0, 24.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ItemStack locket = owner.getMainHandItem().copy();
                    enter(helper, owner, boss);
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    friend.getInventory().add(locket);
                    helper.assertTrue(inside(owner), "folding the boss threw its owner out");
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), friend.position(), 4.0);
                    leave(helper, friend);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void folded(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    Vec3 at = boss.position();
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), at, 6.0);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void otherDimension(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        ServerLevel end = owner.level().getServer().getLevel(Level.END);
        BlockPos at = new BlockPos(8, 200, 8);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    end.setChunkForced(0, 0, true);
                    BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, -1, 6)).forEach(p -> end.setBlock(p, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
                    helper.assertTrue(TamedBosses.get(owner.level().getServer()).release(boss.getUUID(), end, Vec3.atBottomCenterOf(at), 0.0f), "boss wouldn't come out in the end");
                    useDoor(helper, owner);
                    near(helper, owner, end, Vec3.atBottomCenterOf(at), 6.0);
                })
                .thenWaitUntil(() -> helper.assertTrue(TamedBosses.find(boss.getUUID(), owner.level().getServer()) != null, "boss never loaded in the end"))
                .thenExecute(() -> {
                    TamedBosses.find(boss.getUUID(), owner.level().getServer()).discard();
                    end.setChunkForced(0, 0, false);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void roomsApart(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        TamedBosses bosses = TamedBosses.get(owner.level().getServer());
        LairKeeper[] second = new LairKeeper[1];
        BlockPos[] first = new BlockPos[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    first[0] = owner.blockPosition();
                    useDoor(helper, owner);
                    boss.discard();
                    second[0] = lighthouse(helper, owner);
                })
                .thenExecuteAfter(3, () -> {
                    enter(helper, owner, second[0]);
                    int apart = owner.blockPosition().getX() - first[0].getX();
                    helper.assertTrue(Math.abs(apart) >= 1024 && apart % 1024 == 0, "rooms are " + apart + " blocks apart");
                    TamedBosses loaded = reread(owner.level().getServer(), bosses);
                    for (LairKeeper keeper : List.of(boss, second[0])) {
                        int room = bosses.boss(keeper.getUUID()).room();
                        helper.assertTrue(room != TamedBosses.NO_ROOM && loaded.boss(keeper.getUUID()).room() == room, "room lost after a restart");
                        helper.assertTrue(keeper.getUUID().equals(loaded.tenant(room)), "wrong boss in room " + room);
                    }
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void crash(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        MinecraftServer server = owner.level().getServer();
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    leave(helper, owner);
                })
                .thenExecuteAfter(20, () -> {
                    TamedBosses.Boss saved = TamedBosses.get(new SavedDataStorage(DimensionType.getStorageFolder(Level.OVERWORLD, server.getWorldPath(LevelResource.ROOT)).resolve("data"),
                            server.getFixerUpper(), server.registryAccess())).boss(boss.getUUID());
                    helper.assertTrue(saved != null && saved.room() == TamedBosses.get(server).boss(boss.getUUID()).room(), "room was never written to disk");
                })
                .thenSucceed();
    }

    private static void openToOthers(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer visitor = survivor(helper, 0.5, 2.0, 2.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    knock(helper, visitor, boss);
                    helper.assertFalse(inside(visitor), "a stranger got in");
                    enter(helper, owner, boss);
                    owner.setShiftKeyDown(true);
                    useDoor(helper, owner);
                    owner.setShiftKeyDown(false);
                    helper.assertTrue(inside(owner), "sneaking on the door threw the owner out");
                    enter(helper, visitor, boss);
                    visitor.setShiftKeyDown(true);
                    useDoor(helper, visitor);
                    visitor.setShiftKeyDown(false);
                    helper.assertTrue(TamedBosses.get(owner.level().getServer()).boss(boss.getUUID()).open(), "a visitor locked the door");
                    useDoor(helper, visitor);
                    near(helper, visitor, helper.getLevel(), boss.position(), 6.0);
                    leave(helper, visitor);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void keepsChanges(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    ServerLevel rooms = owner.level();
                    BlockPos spot = owner.blockPosition().above();
                    rooms.setBlock(spot, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    rooms.destroyBlock(door(helper, owner).below(), false);
                    useDoor(helper, owner);
                    enter(helper, owner, boss);
                    helper.assertTrue(rooms.getBlockState(spot).is(Blocks.COBWEB), "the room was built again over the player's changes");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void kitchen(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    ServerLevel rooms = owner.level();
                    BlockPos size = new BlockPos(rooms.getStructureManager().get(EntityType.getKey(boss.getType()).withPrefix("interior/")).orElseThrow().getSize());
                    Set<Block> found = BlockPos.betweenClosedStream(owner.blockPosition().subtract(size), owner.blockPosition().offset(size))
                            .map(pos -> rooms.getBlockState(pos).getBlock()).collect(Collectors.toSet());
                    helper.assertFalse(found.contains(Blocks.OBSERVER) || found.contains(Blocks.TARGET), "the room still has its food stand-ins");
                    helper.assertTrue(found.contains(Blocks.HAY_BLOCK), "the kitchen has no food");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void settles(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LighthouseBastion boss = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        bind(helper, boss, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(4, 2, 0));
        Vec3[] at = new Vec3[1];
        float[] yaw = new float[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(boss.canBeCollidedWith(null), "solid while it follows");
                    boss.setStaying(true);
                    move(helper, boss, 4.5, 4.0, 4.5);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(boss.onGround() && boss.getY() < helper.absoluteVec(new Vec3(0, 2.1, 0)).y, "its own legs hold it up at " + helper.relativeVec(boss.position()).y);
                    at[0] = boss.position();
                    yaw[0] = boss.yBodyRot;
                    BossPart leg = part(helper, boss, "leg_br");
                    pig.snapTo(leg.getX(), boss.getY(), leg.getZ() - 3.0);
                    pig.move(MoverType.SELF, new Vec3(0.0, 0.0, 3.0));
                    helper.assertTrue(pig.getZ() < leg.getBoundingBox().minZ && !pig.getBoundingBox().intersects(leg.getBoundingBox()), "walked into a settled leg");
                    boss.push(1.5, 0.0, 1.5);
                    boss.knockback(4.0, 1.0, 1.0, helper.getLevel().damageSources().generic(), 1.0f);
                })
                .thenExecuteAfter(60, () -> {
                    double moved = boss.position().subtract(at[0]).horizontalDistance();
                    helper.assertTrue(moved < 0.01, "settled boss moved " + moved);
                    helper.assertTrue(boss.yBodyRot == yaw[0], "settled boss turned from " + yaw[0] + " to " + boss.yBodyRot);
                    boss.setStaying(false);
                    helper.assertFalse(boss.canBeCollidedWith(null), "still solid after it was told to follow");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void sleep(GameTestHelper helper, ServerPlayer player) {
        BlockPos head = BlockPos.betweenClosedStream(new AABB(player.blockPosition()).inflate(16.0, 32.0, 16.0))
                .filter(p -> player.level().getBlockState(p).getBlock() instanceof BedBlock && player.level().getBlockState(p).getValue(BedBlock.PART) == BedPart.HEAD)
                .map(BlockPos::immutable).findFirst().orElse(null);
        helper.assertTrue(head != null, "no bed in the house");
        player.snapTo(head.getX() + 0.5, head.getY() + 0.6, head.getZ() + 0.5);
        player.startSleepInBed(head).ifLeft(problem -> helper.fail("couldn't sleep: " + problem));
    }

    private static void bed(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        MinecraftServer server = owner.level().getServer();
        ServerLevel overworld = server.overworld();
        GameRules rules = server.getGameRules();
        boolean cycle = rules.get(GameRules.ADVANCE_TIME);
        long time = overworld.getOverworldClockTime();
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    rules.set(GameRules.ADVANCE_TIME, true, server);
                    helper.setTime(18000L);
                })
                .thenExecuteAfter(5, () -> sleep(helper, owner))
                .thenExecuteFor(130, () -> {
                    if (owner.isSleeping()) {
                        owner.doTick();
                    }
                })
                .thenExecute(() -> {
                    long now = overworld.getOverworldClockTime();
                    rules.set(GameRules.ADVANCE_TIME, cycle, server);
                    helper.setTime(time);
                    helper.assertTrue(now >= 24000L && now < 25000L, "still night, time is " + now);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void bedWaits(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer friend = survivor(helper, 0.5, 2.0, 2.5);
        LairKeeper boss = lighthouse(helper, owner);
        ServerLevel overworld = helper.getLevel();
        long time = overworld.getOverworldClockTime();
        boolean[] slept = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    helper.setTime(18000L);
                })
                .thenExecuteAfter(5, () -> sleep(helper, owner))
                .thenExecuteFor(130, () -> {
                    if (owner.isSleeping()) {
                        owner.doTick();
                        slept[0] |= owner.isSleepingLongEnough();
                    }
                })
                .thenExecute(() -> {
                    long now = overworld.getOverworldClockTime();
                    helper.setTime(time);
                    helper.assertTrue(slept[0], "never slept long enough to skip the night");
                    helper.assertTrue(now >= 18000L && now < 19000L, "skipped the night with somebody awake outside, time is " + now);
                    leave(helper, friend);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void weather(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        long[] start = new long[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    server.setWeatherParameters(1000, 0, false, false);
                    server.getGameRules().set(GameRules.ADVANCE_WEATHER, true, server);
                    start[0] = level.getGameTime();
                })
                .thenExecuteAfter(20, () -> {
                    long ticks = level.getGameTime() - start[0];
                    int counted = 1000 - server.getWeatherData().getClearWeatherTime();
                    server.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
                    server.setWeatherParameters(0, 0, false, false);
                    helper.assertTrue(counted == ticks, "weather timer went down " + counted + " in " + ticks + " ticks");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void border(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        WorldBorder outside = owner.level().getServer().overworld().getWorldBorder();
        double size = outside.getSize();
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    outside.setSize(60.0);
                })
                .thenExecuteAfter(3, () -> {
                    double inside = owner.level().getWorldBorder().getSize();
                    outside.setSize(size);
                    helper.assertTrue(inside > 1.0E7, "the house has a border of " + inside);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void riding(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(7, 2, 7));
                    owner.startRiding(pig, true, true);
                    enter(helper, owner, boss);
                    helper.assertFalse(owner.isPassenger() || pig.isVehicle(), "still riding after going in");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void nowhereToStand(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer friend = survivor(helper, 0.5, 2.0, 24.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ItemStack locket = owner.getMainHandItem().copy();
                    enter(helper, owner, boss);
                    TamedBosses.get(owner.level().getServer()).fold(boss);
                    friend.getInventory().add(locket);
                    move(helper, friend, 0.5, 60.0, 24.5);
                    useDoor(helper, owner);
                    near(helper, owner, helper.getLevel(), helper.absoluteVec(new Vec3(0.5, 0.0, 24.5)), 6.0);
                    helper.assertFalse(helper.getLevel().noCollision(owner, owner.getBoundingBox().move(0.0, -0.1, 0.0)), "came out in mid air");
                    leave(helper, friend);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void roof(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        Vec3[] in = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    enter(helper, owner, boss);
                    in[0] = owner.position();
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(owner.position().equals(in[0]), "moved while standing inside");
                    owner.snapTo(in[0].x, in[0].y + 40.0, in[0].z + 5.0);
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(inside(owner) && owner.position().distanceTo(in[0]) < 0.1, "left on the roof at " + owner.position());
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void standing(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        GameTestSequence steps = helper.startSequence().thenExecuteAfter(5, () -> boss.setStaying(true));
        for (Vec3 top : List.of(new Vec3(0.0, 5.98, 2.2), new Vec3(0.0, 4.69, 5.9), new Vec3(0.0, 16.16, -0.56), new Vec3(0.0, 16.66, -0.56))) {
            steps.thenExecute(() -> {
                        Vec3 at = boss.position().add(top);
                        owner.snapTo(at.x, at.y, at.z);
                        owner.verticalCollisionBelow = false;
                    })
                    .thenExecuteAfter(2, () -> helper.assertTrue(owner.verticalCollisionBelow, "a server would kick for flying at " + top));
        }
        steps.thenExecute(() -> {
                    boss.discard();
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void fromTheDeck(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    boss.setStaying(true);
                    owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                })
                .thenExecuteAfter(2, () -> {
                    Vec3 at = boss.position().add(2.75, 5.98, -0.3);
                    owner.snapTo(at.x, at.y, at.z);
                    owner.lookAt(EntityAnchorArgument.Anchor.EYES, owner.getEyePosition().add(-1.0, 0.0, 0.0));
                    owner.interactOn(part(helper, boss, "porch"), InteractionHand.MAIN_HAND, part(helper, boss, "porch").position());
                    helper.assertTrue(inside(owner), "the door on the deck didn't let the player in");
                    boss.discard();
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void noBossInside(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = lighthouse(helper, owner);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ItemStack locket = owner.getMainHandItem();
                    enter(helper, owner, boss);
                    TamedBosses bosses = TamedBosses.get(owner.level().getServer());
                    bosses.fold(boss);
                    BlockPos up = owner.blockPosition().above(60);
                    helper.assertFalse(bosses.release(boss.getUUID(), owner.level(), Vec3.atBottomCenterOf(up), 0.0f), "a boss came out inside a house");
                    useDoor(helper, owner);
                    release(helper, locket, owner, new BlockPos(4, 1, 4));
                    helper.assertFalse(bosses.boss(boss.getUUID()).stored(), "boss lost after a refused release");
                    leave(helper, owner);
                })
                .thenSucceed();
    }
}
