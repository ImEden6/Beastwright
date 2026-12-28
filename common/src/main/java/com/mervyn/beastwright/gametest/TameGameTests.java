package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.entity.AnglerHypnoRing;
import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.CupolaMoonbeam;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.entity.LairMount;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.MedusaNovaRing;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import com.mervyn.beastwright.entity.VictorianDragon;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.item.BoundBoss;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.mervyn.beastwright.gametest.LairGameTests.FLOOR;
import static com.mervyn.beastwright.gametest.LairGameTests.VAULT;
import static com.mervyn.beastwright.gametest.LairGameTests.heart;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.LairGameTests.placeVault;

public class TameGameTests {

    private static final BlockPos BOSS = new BlockPos(4, 2, 4);
    private static final String PLAYER = "tame-test-player";
    private static final List<ChunkPos> FORCED = new ArrayList<>();

    private static final Map<String, Supplier<? extends EntityType<? extends LairKeeper>>> BOSSES = Map.of(
            "victorian_dragon", BWEntities.VICTORIAN_DRAGON,
            "pneumatic_wyvern", BWEntities.PNEUMATIC_WYVERN,
            "lighthouse_bastion", BWEntities.LIGHTHOUSE_BASTION,
            "cupola_orbweaver", BWEntities.CUPOLA_ORBWEAVER,
            "chandelier_medusa", BWEntities.CHANDELIER_MEDUSA,
            "bathysphere_angler", BWEntities.BATHYSPHERE_ANGLER,
            "conservatory_stag", BWEntities.CONSERVATORY_STAG
    );

    static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        BOSSES.forEach((name, type) -> {
            tests.add(each("tame_" + name + "_never_targets_owner", 140, type, TameGameTests::neverTargetsOwner));
            tests.add(each("tame_" + name + "_attacks_nearby_husk", 1200, type, TameGameTests::attacksNearbyHusk));
            tests.add(each("tame_" + name + "_attacks_owners_target", 200, type, TameGameTests::attacksOwnersTarget));
            tests.add(each("tame_" + name + "_stays", 140, type, TameGameTests::stays));
            tests.add(each("tame_" + name + "_follows", 600, type, TameGameTests::follows));
            tests.add(each("tame_" + name + "_defends_its_owner", 140, type, TameGameTests::defendsOwner));
        });
        BOSSES.forEach((name, type) -> tests.add(each("tame_" + name + "_attack_spares_bystanders", 600, type, (helper, boss) -> areaAttack(helper, boss, true))));
        tests.add(test("wild_dragon_tail_whip_hurts_villager", 600, helper -> areaAttack(helper, BWEntities.VICTORIAN_DRAGON.get(), false)));
        tests.add(test("tame_nova_ring_spares_bystanders", 140, helper -> ring(helper, BWEntities.CHANDELIER_MEDUSA.get(), BWEntities.MEDUSA_NOVA_RING.get(), true)));
        tests.add(test("wild_nova_ring_hurts_villager", 140, helper -> ring(helper, BWEntities.CHANDELIER_MEDUSA.get(), BWEntities.MEDUSA_NOVA_RING.get(), false)));
        tests.add(test("tame_hypno_ring_spares_bystanders", 140, helper -> ring(helper, BWEntities.BATHYSPHERE_ANGLER.get(), BWEntities.ANGLER_HYPNO_RING.get(), true)));
        tests.add(test("wild_medusa_nova_hits_player_below", 600, helper -> ringHitsBelow(helper, BWEntities.CHANDELIER_MEDUSA.get(), 4.5)));
        tests.add(test("wild_angler_hypno_hits_player_below", 600, helper -> ringHitsBelow(helper, BWEntities.BATHYSPHERE_ANGLER.get(), 3.0)));
        tests.add(test("wild_medusa_nova_height_is_capped", 200, helper -> ringHeight(helper, BWEntities.CHANDELIER_MEDUSA.get(), true, 3.0)));
        tests.add(test("wild_angler_hypno_height_is_capped", 200, helper -> ringHeight(helper, BWEntities.BATHYSPHERE_ANGLER.get(), true, 3.2)));
        tests.add(test("wild_medusa_nova_depth_is_capped", 200, helper -> ringHeight(helper, BWEntities.CHANDELIER_MEDUSA.get(), false, -8.0)));
        tests.add(test("wild_angler_hypno_depth_is_capped", 200, helper -> ringHeight(helper, BWEntities.BATHYSPHERE_ANGLER.get(), false, -8.0)));
        tests.add(test("tame_moonbeam_spares_bystanders", 140, helper -> beam(helper, BWEntities.CUPOLA_ORBWEAVER.get())));
        tests.add(test("tame_air_lance_spares_bystanders", 140, helper -> beam(helper, BWEntities.PNEUMATIC_WYVERN.get())));
        tests.add(test("tame_records_survive_a_restart", 40, TameGameTests::recordsSurviveRestart));
        tests.add(test("tame_old_boss_takes_a_locket", 40, TameGameTests::oldBossTakesLocket));
        tests.add(test("tame_ingots_heal", 40, TameGameTests::ingotsHeal));
        tests.add(test("tame_releases_into_water", 60, TameGameTests::releasesIntoWater));
        tests.add(test("tame_survives_peaceful", 40, TameGameTests::survivesPeaceful));
        tests.add(test("tame_survives_reload", 40, TameGameTests::survivesReload));
        tests.add(test("tame_uses_one_locket_of_a_stack", 40, helper -> locketTaming(helper, 2)));
        tests.add(test("tame_uses_a_single_locket", 40, helper -> locketTaming(helper, 1)));
        tests.add(test("config_sets_tame_health", 40, TameGameTests::configSetsTameHealth));
        tests.add(test("config_sets_repair_time", 40, TameGameTests::configSetsRepairTime));
        tests.add(test("tame_fold_and_release", 60, TameGameTests::foldAndRelease));
        tests.add(test("tame_breaks_down_and_repairs", 300, TameGameTests::breaksDown));
        tests.add(test("tame_copied_locket_makes_one_boss", 60, TameGameTests::copiedLocket));
        tests.add(test("tame_recovery_at_the_vault", 100, TameGameTests::recovery));
        tests.add(test("tame_vaelith_boss_refuses_itself", 40, TameGameTests::refusesItself));
        Map.<String, Supplier<? extends EntityType<? extends LairMount>>>of("dragon", BWEntities.VICTORIAN_DRAGON, "wyvern", BWEntities.PNEUMATIC_WYVERN).forEach((name, type) -> {
            tests.add(test("mount_" + name + "_saddle", 60, helper -> saddle(helper, type.get())));
            tests.add(test("mount_" + name + "_flies_and_lands", 700, helper -> rides(helper, type.get())));
            tests.add(test("mount_" + name + "_dismount_in_the_air", 200, helper -> bailsOut(helper, type.get())));
            tests.add(test("mount_" + name + "_turns_before_attacking", 100, helper -> turnsFirst(helper, type.get())));
            tests.add(test("mount_" + name + "_falls_when_it_breaks_down", 100, helper -> fallsDead(helper, type.get())));
        });
        for (boolean staying : new boolean[]{false, true}) {
            String suffix = staying ? "_when_staying" : "";
            tests.add(test("tame_dragon_lands" + suffix, 300, helper -> lands(helper, BWEntities.VICTORIAN_DRAGON.get(), staying)));
            tests.add(test("tame_wyvern_lands" + suffix, 300, helper -> lands(helper, BWEntities.PNEUMATIC_WYVERN.get(), staying)));
        }
        return PickedTests.of(tests);
    }

    static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(name, Constants.MOD_ID + "." + name, FLOOR, Rotation.NONE, ticks, 0, true, false, 1, 1, true, helper -> {
            clear(helper);
            body.accept(helper);
        });
    }

    private static TestFunction each(String name, int ticks, Supplier<? extends EntityType<? extends LairKeeper>> type,
                                     BiConsumer<GameTestHelper, EntityType<? extends LairKeeper>> body) {
        return test(name, ticks, helper -> body.accept(helper, type.get()));
    }

    static void clear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ServerPlayer player : List.copyOf(level.getServer().getPlayerList().getPlayers())) {
            leave(helper, player);
        }
        level.getEntitiesOfClass(Entity.class, around(helper)).forEach(Entity::discard);
        for (BlockPos pos : BlockPos.betweenClosed(-1, -1, -1, 8, 6, 8)) {
            if (helper.getBlockState(pos).is(Blocks.BARRIER)) {
                helper.setBlock(pos, pos.getY() < 0 ? Blocks.GRASS_BLOCK : Blocks.AIR);
            }
        }
        FORCED.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
        FORCED.clear();
        ChunkPos.rangeClosed(ChunkPos.containing(helper.absolutePos(BOSS)), 3).forEach(chunk -> {
            if (level.setChunkForced(chunk.x(), chunk.z(), true)) {
                FORCED.add(chunk);
            }
        });
    }

    private static AABB around(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BOSS)).inflate(64.0);
    }

    static ServerPlayer survivor(GameTestHelper helper, double x, double y, double z) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), PLAYER), false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        move(helper, player, x, y, z);
        return player;
    }

    static void move(GameTestHelper helper, Entity entity, double x, double y, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        entity.snapTo(at.x, at.y, at.z, 0.0f, 0.0f);
        if (entity instanceof ServerPlayer player) {
            helper.getLevel().getChunkSource().move(player);
        }
    }

    private static LairKeeper tamed(GameTestHelper helper, EntityType<? extends LairKeeper> type, ServerPlayer owner) {
        LairKeeper boss = helper.spawn(type, BOSS);
        boss.tame(owner);
        return boss;
    }

    static ItemStack bind(GameTestHelper helper, LairKeeper boss, ServerPlayer owner) {
        float health = boss.getHealth();
        boss.setHealth(boss.getMaxHealth() * 0.2f);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get()));
        helper.assertTrue(owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position()).consumesAction(), "weakened boss refused the locket");
        boss.setHealth(health);
        ItemStack bound = owner.getMainHandItem();
        helper.assertTrue(bound.is(BWItems.BOUND_LOCKET.get()), "expected a bound locket in hand, got " + bound);
        return bound;
    }

    static void fold(GameTestHelper helper, LairKeeper boss, ServerPlayer owner) {
        owner.setShiftKeyDown(true);
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        owner.setShiftKeyDown(false);
        helper.assertTrue(boss.isRemoved(), "boss should fold into the locket");
    }

    static void release(GameTestHelper helper, ItemStack locket, ServerPlayer owner, BlockPos floor) {
        owner.setItemInHand(InteractionHand.MAIN_HAND, locket);
        BlockPos at = helper.absolutePos(floor);
        locket.useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }

    private static <T extends LairKeeper> List<T> out(GameTestHelper helper, EntityType<T> type) {
        return helper.getLevel().getEntities(type, around(helper), e -> !e.isRemoved()).stream().map(e -> (T) e).toList();
    }

    private static BoundBoss held(GameTestHelper helper, ItemStack locket) {
        return locket.get(BWItems.BOUND_BOSS.get()).refreshed(helper.getLevel().getServer());
    }

    static Husk husk(GameTestHelper helper, BlockPos pos) {
        return helper.spawnWithNoFreeWill(EntityTypes.HUSK, pos);
    }

    private static boolean hurt(LivingEntity entity) {
        return entity.getHealth() < entity.getMaxHealth();
    }

    private static void neverTargetsOwner(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper boss = tamed(helper, type, owner);
        helper.onEachTick(() -> helper.assertTrue(boss.getTarget() != owner, "tamed boss targeted its owner"));
        helper.startSequence()
                .thenExecuteAfter(70, () -> boss.hurt(owner.damageSources().playerAttack(owner), 2.0f))
                .thenExecuteAfter(60, () -> {
                    helper.assertFalse(hurt(owner), "owner got hurt, health " + owner.getHealth());
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void attacksNearbyHusk(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        Husk husk = husk(helper, new BlockPos(4, 2, 7));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hurt(husk), "husk untouched, boss target " + boss.getTarget() + " husk at " + husk.position().subtract(boss.position()) + " removed " + husk.isRemoved() + " ticks " + boss.tickCount + " sees " + boss.hasLineOfSight(husk)))
                .thenExecute(() -> {
                    helper.assertFalse(hurt(owner), "owner got hurt");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void attacksOwnersTarget(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 2, 7));
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(boss.getTarget() == null, "boss picked a fight with " + boss.getTarget());
                    owner.attack(pig);
                })
                .thenExecuteAfter(5, () -> helper.assertTrue(boss.getTarget() == pig, "boss ignored what its owner hit, target " + boss.getTarget()))
                .thenExecute(() -> leave(helper, owner))
                .thenSucceed();
    }

    private static void stays(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer stranger = survivor(helper, 0.5, 2.0, 2.5);
        LairKeeper boss = tamed(helper, type, owner);
        Husk[] husk = new Husk[1];
        Vec3[] at = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    stranger.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
                    helper.assertFalse(boss.staying(), "a stranger told the boss to stay");
                    owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
                    helper.assertTrue(boss.staying(), "the owner's empty hand didn't make it stay");
                })
                .thenExecuteAfter(20, () -> {
                    at[0] = boss.position();
                    husk[0] = husk(helper, new BlockPos(4, 2, 7));
                })
                .thenExecuteAfter(80, () -> {
                    helper.assertTrue(boss.getTarget() == null, "staying boss has a target " + boss.getTarget());
                    helper.assertFalse(hurt(husk[0]), "staying boss hurt the husk: " + husk[0].getLastDamageSource() + " at " + husk[0].position().subtract(boss.position()) + " health " + husk[0].getHealth());
                    double moved = boss.position().subtract(at[0]).horizontalDistance();
                    helper.assertTrue(moved < 0.1, "staying boss moved " + moved);
                    stranger.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
                    helper.assertTrue(boss.staying(), "a stranger made the boss follow");
                    owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
                    helper.assertFalse(boss.staying(), "the owner's empty hand didn't make it follow");
                    leave(helper, owner);
                    leave(helper, stranger);
                })
                .thenSucceed();
    }

    static void loaded(GameTestHelper helper, double x, double y, double z) {
        helper.assertTrue(helper.getLevel().isPositionEntityTicking(BlockPos.containing(helper.absoluteVec(new Vec3(x, y, z)))), "still loading");
    }

    static void platform(GameTestHelper helper, int x0, int x1, int y, int z0, int z1, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(x0, y, z0, x1, y, z1)) {
            helper.setBlock(pos, block);
        }
    }

    private static void follows(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        platform(helper, -4, 32, 30, -6, 14, Blocks.STONE);
        platform(helper, 14, 34, 80, -6, 14, Blocks.STONE);
        ServerPlayer owner = survivor(helper, 24.5, 31.0, 4.5);
        LairKeeper boss = helper.spawn(type, new BlockPos(4, 31, 4));
        boss.tame(owner);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(boss.distanceTo(owner) < 14.0f, "boss didn't walk over, distance " + boss.distanceTo(owner) + " ticks " + boss.tickCount + " moved " + boss.position().subtract(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 31, 4))))))
                .thenExecute(() -> move(helper, owner, 24.5, 81.0, 4.5))
                .thenWaitUntil(() -> helper.assertTrue(boss.distanceTo(owner) < 12.0f, "boss didn't teleport, distance " + boss.distanceTo(owner) + " target " + boss.getTarget() + " ticks " + boss.tickCount + " height " + (boss.getY() - helper.absolutePos(BOSS).getY())))
                .thenExecute(() -> {
                    boss.discard();
                    platform(helper, -4, 32, 30, -6, 14, Blocks.AIR);
                    platform(helper, 14, 34, 80, -6, 14, Blocks.AIR);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static int activeAttack(LairKeeper boss) {
        return switch (boss) {
            case VictorianDragon dragon -> dragon.activeAttack();
            case PneumaticWyvern wyvern -> wyvern.activeAttack();
            case ChandelierMedusa medusa -> medusa.activeAttack();
            case BathysphereAngler angler -> angler.activeAttack();
            case LighthouseBastion bastion -> bastion.activeAttack();
            case ConservatoryStag stag -> stag.activeAttack();
            default -> ((CupolaOrbweaver) boss).activeAttack();
        };
    }

    private static void forceAreaAttack(LairKeeper boss) {
        int attack = switch (boss) {
            case VictorianDragon dragon -> VictorianDragon.ATK_TAIL_WHIP;
            case PneumaticWyvern wyvern -> PneumaticWyvern.ATK_TAIL_PILEDRIVER;
            case ChandelierMedusa medusa -> ChandelierMedusa.ATK_PRISM_CAGE;
            case BathysphereAngler angler -> BathysphereAngler.ATK_VORTEX_MAUL;
            case LighthouseBastion bastion -> LighthouseBastion.ATK_FORTIFY;
            case ConservatoryStag stag -> ConservatoryStag.ATK_ANTLER_CLEAVE;
            default -> CupolaOrbweaver.ATK_PAVILION_CAGE_DROP;
        };
        if (activeAttack(boss) == 0 || activeAttack(boss) == attack) {
            return;
        }
        switch (boss) {
            case VictorianDragon dragon -> dragon.triggerAttack(attack);
            case PneumaticWyvern wyvern -> wyvern.triggerAttack(attack);
            case ChandelierMedusa medusa -> medusa.triggerAttack(attack);
            case BathysphereAngler angler -> angler.triggerAttack(attack);
            case LighthouseBastion bastion -> bastion.triggerAttack(attack);
            case ConservatoryStag stag -> stag.triggerAttack(attack);
            default -> ((CupolaOrbweaver) boss).triggerAttack(attack);
        }
    }

    private static void areaAttack(GameTestHelper helper, EntityType<? extends LairKeeper> type, boolean tame) {
        ServerPlayer owner = tame ? survivor(helper, 7.5, 2.0, 3.0) : null;
        LairKeeper boss = helper.spawn(type, BOSS);
        if (tame) {
            boss.tame(owner);
        }
        Husk[] husk = new Husk[1];
        Villager[] villager = new Villager[1];
        helper.onEachTick(() -> forceAreaAttack(boss));
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    husk[0] = husk(helper, new BlockPos(7, 2, 4));
                    villager[0] = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(7, 2, 5));
                    boss.setTarget(husk[0]);
                })
                .thenWaitUntil(() -> helper.assertTrue(husk[0] != null && hurt(husk[0]), "area attack never hit the husk"))
                .thenExecute(() -> {
                    if (tame) {
                        helper.assertFalse(hurt(villager[0]), "tamed boss hurt the villager");
                        helper.assertFalse(hurt(owner), "tamed boss hurt its owner");
                        leave(helper, owner);
                    } else {
                        helper.assertTrue(hurt(villager[0]), "wild boss spared the villager");
                    }
                })
                .thenSucceed();
    }

    private static void ring(GameTestHelper helper, EntityType<? extends LairKeeper> type, EntityType<?> ringType, boolean tame) {
        ServerPlayer owner = survivor(helper, 4.5, 2.0, 1.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(type, new BlockPos(1, 4, 1));
        if (tame) {
            boss.tame(owner);
        }
        Husk husk = husk(helper, new BlockPos(4, 2, 7));
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(7, 2, 4));
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    Entity ring = ringType.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                    move(helper, ring, 4.5, 2.5, 4.5);
                    if (ring instanceof MedusaNovaRing nova) {
                        nova.configure(boss, 18);
                    } else {
                        ((AnglerHypnoRing) ring).configure(boss, 18);
                    }
                    helper.getLevel().addFreshEntity(ring);
                })
                .thenExecuteAfter(16, () -> {
                    helper.assertTrue(hurt(husk), "ring missed the husk");
                    if (tame) {
                        helper.assertFalse(hurt(villager) || villager.hasEffect(MobEffects.GLOWING), "tamed boss's ring hit the villager");
                        helper.assertFalse(hurt(owner) || owner.hasEffect(MobEffects.GLOWING), "tamed boss's ring hit its owner");
                    } else {
                        helper.assertTrue(hurt(villager), "wild boss's ring spared the villager");
                        helper.assertTrue(hurt(owner), "wild boss's ring spared the player");
                    }
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void forceRingAttack(LairKeeper boss) {
        if (boss instanceof ChandelierMedusa medusa) {
            if (medusa.activeAttack() != ChandelierMedusa.ATK_NONE && medusa.activeAttack() != ChandelierMedusa.ATK_NOVA_FLARE) {
                medusa.triggerAttack(ChandelierMedusa.ATK_NOVA_FLARE);
            }
        } else if (boss instanceof BathysphereAngler angler) {
            if (angler.activeAttack() != BathysphereAngler.ATK_NONE && angler.activeAttack() != BathysphereAngler.ATK_HYPNO_FLASH) {
                angler.triggerAttack(BathysphereAngler.ATK_HYPNO_FLASH);
            }
        }
    }

    private static List<Entity> rings(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Entity.class, around(helper), e -> e instanceof MedusaNovaRing || e instanceof AnglerHypnoRing);
    }

    private static void ringHitsBelow(GameTestHelper helper, EntityType<? extends LairKeeper> type, double hover) {
        ServerPlayer player = survivor(helper, 1.5, 2.0, 1.5);
        boolean[] seen = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    LairKeeper boss = helper.spawn(type, BOSS);
                    move(helper, boss, 7.0, 2.0 + hover, 7.0);
                    boss.setTarget(player);
                    helper.onEachTick(() -> {
                        forceRingAttack(boss);
                        for (Entity ring : rings(helper)) {
                            if (!seen[0]) {
                                double above = boss.getY() - player.getY();
                                helper.assertTrue(above > hover - 1.5, "boss only " + above + " above the player");
                            }
                            seen[0] = true;
                            helper.assertTrue(Math.abs(ring.getY() - player.getY(0.5)) < 0.01, "ring is " + (ring.getY() - player.getY(0.5)) + " off the player's middle");
                            helper.assertTrue(!(ring instanceof AnglerHypnoRing hypno) || hypno.ringPitch() == 90.0f, "hypno ring isn't flat");
                        }
                    });
                })
                .thenWaitUntil(() -> helper.assertTrue(player.hasEffect(MobEffects.GLOWING), "ring never hit the player, ring seen " + seen[0]))
                .thenExecute(() -> {
                    helper.assertTrue(seen[0], "player glows without a ring");
                    helper.assertTrue(hurt(player), "ring didn't hurt the player");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    private static void ringHeight(GameTestHelper helper, EntityType<? extends LairKeeper> type, boolean above, double expected) {
        Husk husk = husk(helper, new BlockPos(1, above ? 32 : 2, 1));
        husk.setNoGravity(true);
        LairKeeper boss = helper.spawn(type, new BlockPos(4, above ? 2 : 32, 4));
        boss.setTarget(husk);
        double[] height = {Double.NaN};
        helper.onEachTick(() -> {
            forceRingAttack(boss);
            if (Double.isNaN(height[0]) && !rings(helper).isEmpty()) {
                height[0] = rings(helper).getFirst().getY() - boss.yo;
                double gap = husk.getY(0.5) - boss.yo;
                helper.assertTrue(above ? gap > expected + 1.0 : gap < expected - 1.0, "husk too close, " + gap);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(Double.isNaN(height[0]), "no ring, boss target " + boss.getTarget()))
                .thenExecute(() -> helper.assertTrue(Math.abs(height[0] - expected) < 0.01, "ring is " + height[0] + " from the boss, expected " + expected))
                .thenSucceed();
    }

    private static void beam(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 1.5, 7.0, 7.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(type, new BlockPos(1, 2, 1));
        boss.tame(owner);
        Husk husk = husk(helper, new BlockPos(1, 7, 7));
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(1, 7, 7));
        husk.setNoGravity(true);
        villager.setNoGravity(true);
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    boolean moon = boss instanceof CupolaOrbweaver;
                    Vec3 start = moon ? CupolaMoonbeam.anchorFor((CupolaOrbweaver) boss) : helper.absoluteVec(new Vec3(1.5, 7.5, 3.5));
                    Vec3 dir = husk.getBoundingBox().getCenter().subtract(start);
                    float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                    float pitch = (float) -(Mth.atan2(dir.y, dir.horizontalDistance()) * Mth.RAD_TO_DEG);
                    if (moon) {
                        CupolaMoonbeam beam = BWEntities.CUPOLA_MOONBEAM.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                        beam.snapTo(start.x, start.y, start.z);
                        beam.configure(boss, yaw, pitch, 25);
                        helper.getLevel().addFreshEntity(beam);
                    } else {
                        PneumaticAirLance lance = BWEntities.PNEUMATIC_AIR_LANCE.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                        lance.snapTo(start.x, start.y, start.z);
                        lance.configure(boss, yaw, pitch, 12);
                        helper.getLevel().addFreshEntity(lance);
                    }
                })
                .thenExecuteAfter(18, () -> {
                    helper.assertTrue(hurt(husk), "beam missed the husk");
                    helper.assertFalse(hurt(villager), "tamed boss's beam hit the villager");
                    helper.assertFalse(hurt(owner), "tamed boss's beam hit its owner");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void defendsOwner(GameTestHelper helper, EntityType<? extends LairKeeper> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 2, 7));
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    helper.assertTrue(boss.getTarget() == null, "boss picked a fight with " + boss.getTarget());
                    helper.assertTrue(owner.hurtServer(helper.getLevel(), owner.damageSources().mobAttack(pig), 1.0f), "owner didn't get hurt");
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(boss.getTarget() == pig, "boss ignored what hurt its owner, target " + boss.getTarget());
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    static CompoundTag save(Entity entity) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    private static void load(Entity entity, CompoundTag tag) {
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }

    static TamedBosses reread(MinecraftServer server, TamedBosses bosses) {
        return reread(server, saved(server, bosses));
    }

    static CompoundTag saved(MinecraftServer server, TamedBosses bosses) {
        return (CompoundTag) TamedBosses.CODEC.encodeStart(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), bosses).getOrThrow();
    }

    static TamedBosses reread(MinecraftServer server, CompoundTag data) {
        CompoundTag file = new CompoundTag();
        file.put("data", data);
        NbtUtils.addCurrentDataVersion(file);
        try {
            Path folder = Files.createTempDirectory("tamed_bosses");
            Path saved = TamedBosses.TYPE.id().withSuffix(".dat").resolveAgainst(folder);
            Files.createDirectories(saved.getParent());
            NbtIo.writeCompressed(file, saved);
            TamedBosses loaded = TamedBosses.get(new SavedDataStorage(folder, server.getFixerUpper(), server.registryAccess()));
            Files.delete(saved);
            Files.delete(saved.getParent());
            Files.delete(folder);
            return loaded;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void recordsSurviveRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        TamedBosses bosses = TamedBosses.get(server);
        LairKeeper[] kept = new LairKeeper[3];
        List<EntityType<? extends LairKeeper>> types = List.of(BWEntities.CUPOLA_ORBWEAVER.get(), BWEntities.LIGHTHOUSE_BASTION.get(), BWEntities.PNEUMATIC_WYVERN.get());
        for (int i = 0; i < kept.length; i++) {
            kept[i] = helper.spawnWithNoFreeWill(types.get(i), BOSS);
            kept[i].tame(owner);
            kept[i].setGeneration(i + 1);
            bosses.bind(kept[i]);
        }
        LairKeeper stored = kept[1];
        stored.setCustomName(Component.literal("Pharos"));
        stored.setHealth(123.0f);
        bosses.fold(stored);
        kept[2].remove(Entity.RemovalReason.KILLED);
        TamedBosses loaded = reread(server, bosses);
        helper.assertTrue(loaded != bosses, "data wasn't read again");
        for (LairKeeper keeper : kept) {
            TamedBosses.Boss before = bosses.boss(keeper.getUUID());
            TamedBosses.Boss after = loaded.boss(keeper.getUUID());
            helper.assertTrue(after != null, "record lost for " + keeper.getType());
            helper.assertTrue(after.owner().equals(owner.getUUID()), "owner changed");
            helper.assertTrue(after.type().equals(before.type()), "type changed");
            helper.assertTrue(after.name().equals(before.name()), "name changed to " + after.name());
            helper.assertTrue(after.nbt().equals(before.nbt()), "entity data changed");
            helper.assertTrue(after.generation() == keeper.generation(), "generation changed to " + after.generation());
            helper.assertTrue(after.stored() == before.stored(), "stored flag changed");
            helper.assertTrue(after.readyAt() == before.readyAt(), "readyAt changed to " + after.readyAt());
        }
        helper.assertFalse(loaded.boss(kept[0].getUUID()).stored(), "boss that's out loaded as stored");
        helper.assertTrue(loaded.boss(stored.getUUID()).stored() && loaded.boss(stored.getUUID()).readyAt() == 0, "folded boss loaded wrong");
        helper.assertTrue(loaded.boss(stored.getUUID()).name().getString().equals("Pharos"), "custom name lost");
        helper.assertTrue(loaded.boss(kept[2].getUUID()).stored()
                && loaded.boss(kept[2].getUUID()).readyAt() == server.overworld().getGameTime() + BWConfig.get().repairMinutes() * 1200L, "repairing boss loaded wrong");

        helper.assertTrue(loaded.release(stored.getUUID(), level, helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)), 0.0f), "loaded boss wouldn't come out");
        LairKeeper back = (LairKeeper) level.getEntity(stored.getUUID());
        helper.assertTrue(back != null && back != stored, "no boss after release");
        helper.assertTrue(back.getHealth() == 123.0f, "health changed to " + back.getHealth());
        helper.assertTrue(back.getName().getString().equals("Pharos"), "name lost on release");
        helper.assertTrue(owner.getUUID().equals(back.getOwnerUUID()) && back.generation() == 2, "owner or generation lost on release");
        back.discard();
        kept[0].discard();
        leave(helper, owner);
        helper.succeed();
    }

    private static void oldBossTakesLocket(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        ServerPlayer stranger = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<? extends LairKeeper> type = BWEntities.LIGHTHOUSE_BASTION.get();
        CompoundTag old = save(helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS));
        out(helper, type).getFirst().discard();
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(BindingItem.TAMED));
        tags.add(StringTag.valueOf(BindingItem.OWNER_PREFIX + owner.getUUID()));
        old.put("Tags", tags);
        LairKeeper boss = type.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        load(boss, old);
        helper.getLevel().addFreshEntity(boss);
        TamedBosses bosses = TamedBosses.get(helper.getLevel().getServer());

        stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get()));
        stranger.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(stranger.getMainHandItem().is(BWItems.BINDING_LOCKET.get()) && stranger.getMainHandItem().getCount() == 1,
                "stranger's locket changed to " + stranger.getMainHandItem());
        helper.assertTrue(bosses.boss(boss.getUUID()) == null && owner.getUUID().equals(boss.getOwnerUUID()), "stranger claimed the boss");

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get()));
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(owner.getMainHandItem().is(BWItems.BOUND_LOCKET.get()), "owner got " + owner.getMainHandItem());
        helper.assertTrue(held(helper, owner.getMainHandItem()).boss().equals(boss.getUUID()), "locket is for another boss");
        helper.assertTrue(bosses.boss(boss.getUUID()) != null, "no record for the old boss");
        fold(helper, boss, owner);
        leave(helper, owner);
        leave(helper, stranger);
        helper.succeed();
    }

    private static void ingotsHeal(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        boss.tame(owner);
        for (Item ingot : List.of(Items.IRON_INGOT, Items.COPPER_INGOT)) {
            boss.setHealth(boss.getMaxHealth() - 40.0f);
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ingot, 3));
            owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
            helper.assertTrue(boss.getHealth() == boss.getMaxHealth() - 15.0f, ingot + " healed to " + boss.getHealth());
            helper.assertTrue(owner.getMainHandItem().getCount() == 2, ingot + " not used up");
            boss.setHealth(boss.getMaxHealth());
            owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
            helper.assertTrue(owner.getMainHandItem().getCount() == 2, ingot + " used at full health");
        }
        leave(helper, owner);
        helper.succeed();
    }

    private static void releasesIntoWater(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<? extends LairKeeper> type = BWEntities.BATHYSPHERE_ANGLER.get();
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.BATHYSPHERE_ANGLER.get(), BOSS);
        ItemStack locket = bind(helper, boss, owner);
        fold(helper, boss, owner);
        BlockPos water = new BlockPos(4, 10, 4);
        helper.setBlock(water, Blocks.WATER);
        move(helper, owner, 4.5, 12.0, 4.5);
        owner.setXRot(90.0f);
        owner.setItemInHand(InteractionHand.MAIN_HAND, locket);
        owner.gameMode.useItem(owner, helper.getLevel(), locket, InteractionHand.MAIN_HAND);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(out(helper, type).size() == 1, "boss didn't come out into the water");
                    helper.assertTrue(out(helper, type).getFirst().isInWater(), "boss came out dry");
                    helper.setBlock(water, Blocks.AIR);
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void survivesPeaceful(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper tame = tamed(helper, BWEntities.PNEUMATIC_WYVERN.get(), owner);
        LairKeeper wild = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        MinecraftServer server = helper.getLevel().getServer();
        Difficulty before = helper.getLevel().getDifficulty();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        tame.checkDespawn();
        wild.checkDespawn();
        server.setDifficulty(before, true);
        helper.assertFalse(tame.isRemoved(), "tamed boss despawned on peaceful");
        helper.assertTrue(wild.isRemoved(), "wild boss survived peaceful");
        leave(helper, owner);
        helper.succeed();
    }

    private static void survivesReload(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper boss = tamed(helper, BWEntities.CUPOLA_ORBWEAVER.get(), owner);
        boss.setStaying(true);
        boss.setGeneration(3);
        CompoundTag saved = save(boss);
        LairKeeper loaded = BWEntities.CUPOLA_ORBWEAVER.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        load(loaded, saved);
        helper.assertTrue(owner.getUUID().equals(loaded.getOwnerUUID()), "owner lost on reload");
        helper.assertTrue(loaded.staying(), "stay mode lost on reload");
        helper.assertTrue(loaded.generation() == 3, "generation lost on reload");

        CompoundTag old = save(BWEntities.CUPOLA_ORBWEAVER.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED));
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(BindingItem.TAMED));
        tags.add(StringTag.valueOf(BindingItem.OWNER_PREFIX + owner.getUUID()));
        old.put("Tags", tags);
        LairKeeper legacy = BWEntities.CUPOLA_ORBWEAVER.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        load(legacy, old);
        helper.assertTrue(owner.getUUID().equals(legacy.getOwnerUUID()), "old save lost its owner");
        helper.assertTrue(legacy.tamed() && !legacy.staying(), "old save should load tamed and following");
        leave(helper, owner);
        helper.succeed();
    }

    private static void locketTaming(GameTestHelper helper, int count) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        boss.setHealth(boss.getMaxHealth() * 0.2f);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get(), count));
        helper.assertTrue(owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position()).consumesAction(), "weakened boss refused the locket");
        int empty = 0;
        List<ItemStack> bound = new ArrayList<>();
        for (int i = 0; i < owner.getInventory().getContainerSize(); i++) {
            ItemStack stack = owner.getInventory().getItem(i);
            if (stack.is(BWItems.BINDING_LOCKET.get())) {
                empty += stack.getCount();
            } else if (stack.is(BWItems.BOUND_LOCKET.get())) {
                bound.add(stack);
            }
        }
        helper.assertTrue(empty == count - 1, "expected " + (count - 1) + " empty lockets, got " + empty);
        helper.assertTrue(bound.size() == 1, "expected one bound locket, got " + bound.size());
        helper.assertTrue(held(helper, bound.getFirst()).boss().equals(boss.getUUID()), "bound locket is for another boss");
        helper.assertTrue(owner.getUUID().equals(boss.getOwnerUUID()), "boss has no owner");
        leave(helper, owner);
        helper.succeed();
    }

    private static boolean takesLocket(GameTestHelper helper, ServerPlayer owner, float health, float config) {
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        boss.setHealth(boss.getMaxHealth() * health);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get()));
        BWConfig was = BWConfig.get();
        BWConfig.use(LairGameTests.taming(config, was.repairMinutes(), was.lairResetSeconds()));
        try {
            owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
            return boss.tamed();
        } finally {
            BWConfig.use(was);
            boss.discard();
        }
    }

    private static void configSetsTameHealth(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        helper.assertTrue(takesLocket(helper, owner, 0.4f, 0.5f), "40% health should be low enough for 0.5");
        helper.assertFalse(takesLocket(helper, owner, 0.6f, 0.5f), "60% health should be too much for 0.5");
        helper.assertTrue(takesLocket(helper, owner, 1.0f, 1.0f), "1 should tame at full health");
        helper.assertFalse(takesLocket(helper, owner, 0.01f, 0.0f), "0 should turn taming off");
        leave(helper, owner);
        helper.succeed();
    }

    private static void configSetsRepairTime(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        MinecraftServer server = helper.getLevel().getServer();
        BWConfig was = BWConfig.get();
        try {
            for (int minutes : List.of(0, 3)) {
                LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
                ItemStack locket = bind(helper, boss, owner);
                BWConfig.use(LairGameTests.taming(was.tameAtHealth(), minutes, was.lairResetSeconds()));
                boss.remove(Entity.RemovalReason.KILLED);
                long wait = TamedBosses.get(server).boss(boss.getUUID()).readyAt() - server.overworld().getGameTime();
                helper.assertTrue(wait == minutes * 1200L, minutes + " min repair takes " + wait + " ticks");
                BoundBoss.Status status = held(helper, locket).status();
                helper.assertTrue(status == (minutes == 0 ? BoundBoss.Status.STORED : BoundBoss.Status.REPAIRING), minutes + " min repair says " + status);
            }
        } finally {
            BWConfig.use(was);
        }
        leave(helper, owner);
        helper.succeed();
    }

    private static void foldAndRelease(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<? extends LairKeeper> type = BWEntities.LIGHTHOUSE_BASTION.get();
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        boss.setCustomName(Component.literal("Pharos"));
        ItemStack locket = bind(helper, boss, owner);
        boss.setHealth(123.0f);
        fold(helper, boss, owner);
        platform(helper, 2, 6, 2, 2, 6, Blocks.STONE);
        release(helper, locket, owner, new BlockPos(4, 1, 4));
        helper.assertTrue(out(helper, type).isEmpty(), "boss came out inside blocks");
        helper.assertTrue(held(helper, locket).status() == BoundBoss.Status.STORED, "refused release should keep it stored");
        platform(helper, 2, 6, 2, 2, 6, Blocks.AIR);
        release(helper, locket, owner, new BlockPos(4, 1, 4));
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    List<? extends LairKeeper> bosses = out(helper, type);
                    helper.assertTrue(bosses.size() == 1, "expected the boss back, got " + bosses.size());
                    LairKeeper back = bosses.getFirst();
                    helper.assertTrue(back.getUUID().equals(boss.getUUID()), "uuid changed");
                    helper.assertTrue(back.getHealth() == 123.0f, "health changed to " + back.getHealth());
                    helper.assertTrue(back.getCustomName() != null && back.getCustomName().getString().equals("Pharos"), "name lost");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void breaksDown(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<? extends LairKeeper> type = BWEntities.VICTORIAN_DRAGON.get();
        LairKeeper boss = helper.spawn(type, BOSS);
        ItemStack locket = bind(helper, boss, owner);
        boss.hurt(owner.damageSources().playerAttack(owner), 100000.0f);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(boss.isRemoved(), "dying boss still around"))
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).isEmpty(), "tamed boss dropped items");
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around(helper)).isEmpty(), "tamed boss dropped xp");
                    helper.assertTrue(held(helper, locket).status() == BoundBoss.Status.REPAIRING, "locket says " + held(helper, locket).status());
                    release(helper, locket, owner, new BlockPos(4, 1, 4));
                    helper.assertTrue(out(helper, type).isEmpty(), "boss came out before it was repaired");
                    ServerLevelData data = (ServerLevelData) helper.getLevel().getServer().overworld().getLevelData();
                    long now = data.getGameTime();
                    data.setGameTime(now + BWConfig.get().repairMinutes() * 1200L);
                    release(helper, locket, owner, new BlockPos(4, 1, 4));
                    data.setGameTime(now);
                })
                .thenExecuteAfter(5, () -> {
                    List<? extends LairKeeper> bosses = out(helper, type);
                    helper.assertTrue(bosses.size() == 1, "repaired boss didn't come out");
                    LairKeeper back = bosses.getFirst();
                    helper.assertTrue(back.isAlive() && back.getHealth() == back.getMaxHealth(), "came out with health " + back.getHealth());
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void copiedLocket(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<? extends LairKeeper> type = BWEntities.LIGHTHOUSE_BASTION.get();
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        ItemStack locket = bind(helper, boss, owner);
        ItemStack copy = locket.copy();
        fold(helper, boss, owner);
        release(helper, locket, owner, new BlockPos(2, 1, 4));
        release(helper, copy, owner, new BlockPos(6, 1, 4));
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(out(helper, type).size() == 1, "expected one boss, got " + out(helper, type).size());
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void recovery(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        placeVault(helper);
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        ServerPlayer stranger = survivor(helper, 0.5, 2.0, 0.5);
        EntityType<VictorianDragon> type = BWEntities.VICTORIAN_DRAGON.get();
        ItemStack[] locket = new ItemStack[2];
        CompoundTag[] stale = new CompoundTag[1];
        VictorianDragon[] copy = new VictorianDragon[2];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    VictorianDragon boss = out(helper, type).getFirst();
                    locket[0] = bind(helper, boss, owner).copy();
                    stale[0] = save(boss);

                    useOnVault(helper, stranger);
                    helper.assertTrue(stranger.getMainHandItem().is(BWItems.BINDING_LOCKET.get()), "stranger got " + stranger.getMainHandItem());
                    helper.assertFalse(boss.isRemoved(), "stranger recalled the boss");

                    useOnVault(helper, owner);
                    locket[1] = owner.getMainHandItem();
                    helper.assertTrue(heart.state().bosses().getFirst().uuid().equals(boss.getUUID()), "heart lost the boss");
                    helper.assertTrue(locket[1].is(BWItems.BOUND_LOCKET.get()), "no new locket, got " + locket[1]);
                    helper.assertTrue(boss.isRemoved(), "recovered boss is still out");
                    helper.assertTrue(held(helper, locket[0]).status() == BoundBoss.Status.DEAD, "old locket is " + held(helper, locket[0]).status());
                    release(helper, locket[0], owner, new BlockPos(4, 1, 4));
                    helper.assertTrue(out(helper, type).isEmpty(), "old locket released the boss");

                    copy[0] = type.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                    load(copy[0], stale[0].copy());
                    helper.getLevel().addFreshEntity(copy[0]);
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(copy[0].isRemoved(), "stale copy of a stored boss stayed");
                    release(helper, locket[1], owner, new BlockPos(4, 1, 4));
                    helper.assertTrue(out(helper, type).size() == 1, "new locket didn't release the boss");
                    out(helper, type).getFirst().discard();
                    copy[1] = type.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                    load(copy[1], stale[0].copy());
                    helper.getLevel().addFreshEntity(copy[1]);
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(copy[1].isRemoved(), "stale copy with the old generation stayed");
                    leave(helper, owner);
                    leave(helper, stranger);
                })
                .thenSucceed();
    }

    private static void useOnVault(GameTestHelper helper, ServerPlayer player) {
        ItemStack empty = new ItemStack(BWItems.BINDING_LOCKET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, empty);
        player.setShiftKeyDown(true);
        BlockPos at = helper.absolutePos(VAULT);
        player.gameMode.useItemOn(player, helper.getLevel(), empty, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        player.setShiftKeyDown(false);
    }

    private static void refusesItself(GameTestHelper helper) {
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.CHANDELIER_MEDUSA.get(), BOSS);
        boss.addTag(LairHeartBlockEntity.VAELITH_TAMED);
        boss.setTarget(boss);
        helper.assertTrue(boss.getTarget() == null, "Vaelith boss targeted itself");
        Husk husk = husk(helper, new BlockPos(1, 2, 1));
        boss.setTarget(husk);
        helper.assertTrue(boss.getTarget() == husk, "Vaelith boss refused a husk");
        helper.succeed();
    }

    private static void lands(GameTestHelper helper, EntityType<? extends LairKeeper> type, boolean staying) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = tamed(helper, type, owner);
        move(helper, boss, 4.5, 12.0, 4.5);
        ((LairMount) boss).setFlightState(LairMount.STATE_AIRBORNE);
        helper.startSequence()
                .thenExecuteAfter(1, () -> {
                    if (staying) {
                        boss.setStaying(true);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(((LairMount) boss).flightState() == LairMount.STATE_GROUNDED && boss.onGround() && !boss.isNoGravity(),
                        "still up, state " + ((LairMount) boss).flightState() + " height " + (boss.getY() - helper.absolutePos(BOSS).getY())))
                .thenExecute(() -> leave(helper, owner))
                .thenSucceed();
    }

    private static LairMount mounted(GameTestHelper helper, EntityType<? extends LairMount> type, ServerPlayer owner) {
        LairMount boss = (LairMount) tamed(helper, type, owner);
        boss.equipSaddle(new ItemStack(Items.SADDLE), null);
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(owner.getVehicle() == boss && boss.ridden(), "owner couldn't mount");
        owner.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        for (int id = 1; id <= 20; id++) {
            owner.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(id));
        }
        return boss;
    }

    private static void steer(LairMount boss, ServerPlayer rider, double dy) {
        rider.connection.tick();
        boolean onGround = !boss.level().noBlockCollision(boss, boss.getBoundingBox().move(0.0, dy - 0.01, 0.0));
        rider.connection.handleMoveVehicle(new ServerboundMoveVehiclePacket(boss.position().add(0.0, dy, 0.0), boss.getYRot(), boss.getXRot(), onGround));
    }

    private static void saddle(GameTestHelper helper, EntityType<? extends LairMount> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        ServerPlayer stranger = survivor(helper, 0.5, 2.0, 2.5);
        LairMount boss = (LairMount) helper.spawn(type, BOSS);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertFalse(boss.isSaddled(), "a wild boss took a saddle");
        boss.tame(owner);
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(boss.isSaddled() && owner.getMainHandItem().isEmpty(), "the saddle didn't go on");
        helper.assertTrue(save(boss).getBooleanOr("Saddled", false), "the saddle isn't saved");

        stranger.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertFalse(stranger.isPassenger(), "a stranger got on");
        owner.setShiftKeyDown(true);
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(boss.staying() && !owner.isPassenger(), "sneaking with an empty hand should still make it stay");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertTrue(!boss.isSaddled() && owner.getInventory().countItem(Items.SADDLE) == 1, "shears didn't give the saddle back");
        owner.setShiftKeyDown(false);
        owner.interactOn(boss, InteractionHand.MAIN_HAND, boss.position());
        helper.assertFalse(owner.isPassenger(), "rode it with no saddle");
        leave(helper, owner);
        leave(helper, stranger);
        boss.discard();
        helper.succeed();
    }

    private static void rides(GameTestHelper helper, EntityType<? extends LairMount> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairMount boss = mounted(helper, type, owner);
        double floor = boss.getY();
        double[] climb = new double[1];
        int[] shots = new int[1];
        int[] last = new int[1];
        Husk[] husk = new Husk[1];
        Villager[] villager = new Villager[1];
        helper.onEachTick(() -> {
            if (!owner.isPassenger()) {
                return;
            }
            double dy = boss.flightState() == LairMount.STATE_AIRBORNE || boss.isNoGravity() ? Mth.clamp(floor + climb[0] - boss.getY(), -0.5, 0.24) : 0.0;
            steer(boss, owner, dy);
            if (boss.activeAttack() != 0 && last[0] == 0) {
                shots[0]++;
            }
            last[0] = boss.activeAttack();
        });
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    climb[0] = 9.0;
                    owner.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(owner, ServerboundPlayerCommandPacket.Action.START_RIDING_JUMP, 80));
                    helper.assertTrue(boss.flightState() == LairMount.STATE_TAKING_OFF, "it didn't take off");
                })
                .thenExecuteAfter(280, () -> {
                    helper.assertTrue(boss.flightState() == LairMount.STATE_AIRBORNE, "it came down on its own, state " + boss.flightState());
                    helper.assertTrue(save(boss).getBooleanOr("Flying", false), "it would forget it's flying after a reload");
                    helper.assertTrue(boss.getY() - floor > 8.5, "it only got up to " + (boss.getY() - floor));
                    husk[0] = husk(helper, new BlockPos(4, 2, 14));
                    villager[0] = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(5, 2, 14));
                    husk[0].setNoGravity(true);
                    villager[0].setNoGravity(true);
                    helper.assertTrue(shots[0] == 0, "it attacked before the rider clicked");
                })
                .thenExecuteAfter(1, () -> {
                    owner.lookAt(EntityAnchorArgument.Anchor.EYES, husk[0].getBoundingBox().getCenter());
                    owner.setYHeadRot(owner.getYRot());
                    owner.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
                })
                .thenExecuteFor(70, () -> owner.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND)))
                .thenExecute(() -> {
                    helper.assertTrue(shots[0] == 1, "expected one attack in 4 seconds, got " + shots[0]);
                    helper.assertTrue(hurt(husk[0]), "the attack missed what the rider looked at");
                    helper.assertFalse(hurt(villager[0]), "the attack hit the villager");
                    helper.assertFalse(hurt(owner), "the rider got hurt");
                })
                .thenExecuteFor(20, () -> owner.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND)))
                .thenExecute(() -> {
                    helper.assertTrue(shots[0] == 2, "it didn't attack again after the cooldown, shots " + shots[0]);
                    climb[0] = -1.0;
                })
                .thenWaitUntil(() -> helper.assertTrue(boss.flightState() == LairMount.STATE_GROUNDED && boss.onGround(),
                        "still up, state " + boss.flightState() + " height " + (boss.getY() - floor)))
                .thenExecute(() -> owner.setShiftKeyDown(true))
                .thenExecuteAfter(3, () -> {
                    helper.assertFalse(owner.isPassenger(), "sneaking didn't get the rider off");
                    helper.assertFalse(boss.getBoundingBox().intersects(owner.getBoundingBox()), "the rider got off inside the boss");
                    helper.assertTrue(Math.abs(owner.getY() - floor) < 1.1, "the rider got off at height " + (owner.getY() - floor));
                    helper.assertFalse(owner.hasEffect(MobEffects.SLOW_FALLING), "slow falling on the ground");
                    helper.assertFalse(hurt(owner), "the rider got hurt");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void turnsFirst(GameTestHelper helper, EntityType<? extends LairMount> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairMount boss = mounted(helper, type, owner);
        helper.startSequence()
                .thenExecuteAfter(12, () -> {
                    owner.setYRot(boss.getYRot() + 180.0f);
                    owner.connection.handleAnimate(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
                })
                .thenExecuteAfter(15, () -> {
                    helper.assertTrue(boss.activeAttack() == 0, "it attacked with its back to the target");
                    boss.setYRot(owner.getYRot() - 20.0f);
                })
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(boss.activeAttack() != 0, "it turned round and didn't attack");
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }

    private static void fallsDead(GameTestHelper helper, EntityType<? extends LairMount> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairMount boss = mounted(helper, type, owner);
        move(helper, boss, 4.5, 14.0, 4.5);
        boss.setFlightState(LairMount.STATE_AIRBORNE);
        double from = boss.getY();
        helper.startSequence()
                .thenExecuteAfter(2, () -> boss.setHealth(0.0f))
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(from - boss.getY() > 8.0, "it hung in the air, fell " + (from - boss.getY()));
                    helper.assertFalse(hurt(owner), "the rider got hurt");
                    boss.discard();
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void bailsOut(GameTestHelper helper, EntityType<? extends LairMount> type) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairMount boss = mounted(helper, type, owner);
        move(helper, boss, 4.5, 14.0, 4.5);
        boss.setFlightState(LairMount.STATE_AIRBORNE);
        boss.setOnGround(false);
        helper.startSequence()
                .thenExecuteAfter(2, () -> owner.setShiftKeyDown(true))
                .thenExecuteAfter(3, () -> {
                    helper.assertFalse(owner.isPassenger(), "sneaking didn't get the rider off");
                    helper.assertTrue(owner.hasEffect(MobEffects.SLOW_FALLING), "no slow falling");
                    move(helper, owner, 0.5, 2.0, 0.5);
                    owner.setOnGround(true);
                })
                .thenExecuteAfter(2, () -> helper.assertFalse(owner.hasEffect(MobEffects.SLOW_FALLING), "slow falling stayed after landing"))
                .thenWaitUntil(() -> helper.assertTrue(boss.flightState() == LairMount.STATE_GROUNDED, "the boss stayed up"))
                .thenExecute(() -> {
                    leave(helper, owner);
                    boss.discard();
                })
                .thenSucceed();
    }
}
