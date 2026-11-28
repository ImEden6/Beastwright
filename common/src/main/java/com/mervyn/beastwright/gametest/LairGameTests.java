package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.block.RewardVaultBlock;
import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

public class LairGameTests {

    private static final String FLOOR = "beastwright:gametest/floor";
    private static final String LAIR = "beastwright:gametest/lair";
    private static final BlockPos HEART = new BlockPos(4, 1, 4);
    private static final BlockPos VAULT = new BlockPos(1, 2, 6);
    private static final BoundingBox ARENA = new BoundingBox(-4, 1, -4, 3, 4, 3);
    private static final BlockPos SPAWN = new BlockPos(0, 1, 0);

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("heart_spawns_boss_once", 100, LairGameTests::heartSpawnsBossOnce));
        tests.add(test("fight_resets_after_60s", 1400, LairGameTests::fightResetsAfter60s));
        tests.add(test("kill_defeats_and_opens_vault", 100, LairGameTests::killDefeatsAndOpensVault));
        tests.add(test("binding_tame_defeats", 100, LairGameTests::bindingTameDefeats));
        tests.add(test("opera_needs_both_marionettes", 100, LairGameTests::operaNeedsBothMarionettes));
        tests.add(test("untameable_ignores_binding", 100, LairGameTests::untameableIgnoresBinding));
        tests.add(new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".rotated_lair_turns_the_arena", LAIR, Rotation.CLOCKWISE_90, 100, 0, true, LairGameTests::rotatedLairTurnsTheArena));
        return tests;
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(Constants.MOD_ID, Constants.MOD_ID + "." + name, FLOOR, ticks, 0, true, body);
    }

    private static LairHeartBlockEntity heart(GameTestHelper helper, String... bosses) {
        helper.setBlock(HEART, BWBlocks.LAIR_HEART.get());
        LairHeartBlockEntity heart = helper.getBlockEntity(HEART);
        heart.configure(Arrays.stream(bosses).map(b -> ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, b)).toList(), ARENA, SPAWN);
        return heart;
    }

    private static ServerPlayer enter(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0f, 0.0f);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static List<LairBossStub> alive(GameTestHelper helper, String boss) {
        return helper.getEntities(BWEntities.boss(boss)).stream().filter(LivingEntity::isAlive).toList();
    }

    private static void placeVault(GameTestHelper helper) {
        helper.setBlock(VAULT, BWBlocks.REWARD_VAULT.get());
        helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
    }

    private static void heartSpawnsBossOnce(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "heart spawned with nobody in the arena");
                    helper.assertTrue(alive(helper, "victorian_dragon").isEmpty(), "boss showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(40, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(heart.state().spawned(), "heart should be spawned");
                    List<LairBossStub> bosses = alive(helper, "victorian_dragon");
                    helper.assertTrue(bosses.size() == 1, "expected one boss, got " + bosses.size());
                    helper.assertTrue(bosses.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the boss uuid");
                    helper.assertTrue(bosses.getFirst().isPersistenceRequired(), "boss should be persistent");
                    helper.assertTrue(bosses.getFirst().hasRestriction(), "boss should be tethered to the arena");
                })
                .thenSucceed();
    }

    private static void fightResetsAfter60s(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().spawned(), "heart should be spawned");
                    leave(helper, player);
                })
                .thenExecuteAfter(LairHeartBlockEntity.RESET_TICKS - 60, () -> {
                    helper.assertTrue(heart.state().spawned(), "fight reset before 60 s");
                    helper.assertTrue(alive(helper, "victorian_dragon").size() == 1, "boss left before 60 s");
                })
                .thenExecuteAfter(100, () -> {
                    helper.assertFalse(heart.state().spawned(), "fight should reset after 60 s");
                    helper.assertFalse(heart.state().defeated(), "a reset isn't a defeat");
                    helper.assertTrue(alive(helper, "victorian_dragon").isEmpty(), "boss should despawn into the heart");
                    helper.assertTrue(heart.state().bosses().getFirst().uuid() == null, "heart kept the old boss uuid");
                })
                .thenSucceed();
    }

    private static void killDefeatsAndOpensVault(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    alive(helper, "victorian_dragon").getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(30, () -> {
                    leave(helper, player);
                    helper.assertTrue(alive(helper, "victorian_dragon").isEmpty(), "dormant heart respawned the boss");
                })
                .thenSucceed();
    }

    private static void bindingTameDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    LairBossStub boss = alive(helper, "victorian_dragon").getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health boss took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened boss refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "boss should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(alive(helper, "victorian_dragon").size() == 1, "tamed boss should stay alive");
                })
                .thenSucceed();
    }

    private static void operaNeedsBothMarionettes(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "prima_marionette", "harlequin_marionette");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(alive(helper, "prima_marionette").size() == 1, "prima should spawn");
                    helper.assertTrue(alive(helper, "harlequin_marionette").size() == 1, "harlequin should spawn with prima");
                    alive(helper, "prima_marionette").getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(heart.state().defeated(), "opera defeated with harlequin still up");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    alive(helper, "harlequin_marionette").getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "opera should be defeated once both are down");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenSucceed();
    }

    private static void untameableIgnoresBinding(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "belfry_colossus");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    LairBossStub boss = alive(helper, "belfry_colossus").getFirst();
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "untameable boss took the locket");
                    helper.assertFalse(boss.getTags().contains(BindingItem.TAMED), "untameable boss got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "untameable boss defeated by the locket");
                    helper.assertTrue(alive(helper, "belfry_colossus").size() == 1, "boss should still be up");
                })
                .thenSucceed();
    }

    private static void rotatedLairTurnsTheArena(GameTestHelper helper) {
        BlockPos heartPos = new BlockPos(6, 1, 6);
        BlockPos vault = new BlockPos(3, 2, 2);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 2.0, 2.5));
        player.moveTo(at.x, at.y, at.z, 0.0f, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockPresent(BWBlocks.LAIR_HEART.get(), heartPos);
                    LairHeartBlockEntity heart = helper.getBlockEntity(heartPos);
                    helper.assertTrue(heart.state().spawned(), "heart didn't see a player in the turned arena");
                    LairBossStub boss = alive(helper, "victorian_dragon").getFirst();
                    Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 2, 3)));
                    helper.assertTrue(boss.position().distanceTo(home) < 2.0, "boss spawned at " + boss.position() + ", not the turned spawn " + home);
                    helper.assertBlockProperty(vault, RewardVaultBlock.SEALED, true);
                    boss.kill();
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    LairHeartBlockEntity heart = helper.getBlockEntity(heartPos);
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the heart");
                    helper.assertBlockProperty(vault, RewardVaultBlock.SEALED, false);
                })
                .thenSucceed();
    }
}
