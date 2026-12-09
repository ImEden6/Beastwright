package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.block.RewardVaultBlock;
import com.mervyn.beastwright.entity.AnglerHypnoRing;
import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mervyn.beastwright.entity.CathedralColossus;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.ColossusMarionette;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.CupolaMoonbeam;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mervyn.beastwright.entity.KintsugiKilnShard;
import com.mervyn.beastwright.entity.KintsugiMoltenBeam;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.MedusaNovaRing;
import com.mervyn.beastwright.entity.MothPrismBeam;
import com.mervyn.beastwright.entity.MothTornado;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mervyn.beastwright.entity.OrreryMawBeam;
import com.mervyn.beastwright.entity.OrreryNovaRing;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import com.mervyn.beastwright.entity.PrimaMarionette;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.entity.VictorianDragon;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import com.mervyn.beastwright.worldgen.LairCavern;
import com.mervyn.beastwright.worldgen.LairCavernPiece;
import com.mervyn.beastwright.worldgen.LairStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.Fluids;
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
        tests.add(test("moth_heart_spawns_moth", 100, LairGameTests::mothHeartSpawnsMoth));
        tests.add(test("moth_untameable_ignores_locket", 100, LairGameTests::mothUntameableIgnoresLocket));
        tests.add(test("moth_kill_defeats_and_opens_vault", 120, LairGameTests::mothKillDefeatsAndOpensVault));
        tests.add(test("moth_prism_beam_damages_target", 100, LairGameTests::mothPrismBeamDamagesTarget));
        tests.add(test("moth_tornado_lifts_and_damages_target", 100, LairGameTests::mothTornadoLiftsAndDamagesTarget));
        tests.add(test("colossus_heart_spawns_colossus", 100, LairGameTests::colossusHeartSpawnsColossus));
        tests.add(test("colossus_untameable_ignores_locket", 100, LairGameTests::colossusUntameableIgnoresLocket));
        tests.add(test("colossus_kill_defeats_and_opens_vault", 120, LairGameTests::colossusKillDefeatsAndOpensVault));
        tests.add(test("conservatory_stag_heart_spawns_and_defeats", 120, LairGameTests::conservatoryStagHeartSpawnsAndDefeats));
        tests.add(test("conservatory_stag_untameable_ignores_locket", 100, LairGameTests::conservatoryStagUntameableIgnoresLocket));
        tests.add(test("lighthouse_bastion_tameable_defeats", 100, LairGameTests::lighthouseBastionTameableDefeats));
        tests.add(test("cathedral_colossus_heart_spawns_and_defeats", 120, LairGameTests::cathedralColossusHeartSpawnsAndDefeats));
        tests.add(test("pneumatic_wyvern_tameable_defeats", 100, LairGameTests::pneumaticWyvernTameableDefeats));
        tests.add(test("pneumatic_air_lance_damages_target", 60, LairGameTests::pneumaticAirLanceDamagesTarget));
        tests.add(test("kintsugi_serpent_heart_spawns_and_defeats", 120, LairGameTests::kintsugiSerpentHeartSpawnsAndDefeats));
        tests.add(test("kintsugi_serpent_untameable_ignores_locket", 100, LairGameTests::kintsugiSerpentUntameableIgnoresLocket));
        tests.add(test("kintsugi_kiln_shard_damages_target", 60, LairGameTests::kintsugiKilnShardDamagesTarget));
        tests.add(test("kintsugi_molten_beam_damages_target", 80, LairGameTests::kintsugiMoltenBeamDamagesTarget));
        tests.add(test("chandelier_medusa_tameable_defeats", 100, LairGameTests::chandelierMedusaTameableDefeats));
        tests.add(test("medusa_nova_ring_damages_target", 60, LairGameTests::medusaNovaRingDamagesTarget));
        tests.add(test("cupola_orbweaver_tameable_defeats", 100, LairGameTests::cupolaOrbweaverTameableDefeats));
        tests.add(test("cupola_moonbeam_damages_target", 80, LairGameTests::cupolaMoonbeamDamagesTarget));
        tests.add(test("bathysphere_angler_tameable_defeats", 100, LairGameTests::bathysphereAnglerTameableDefeats));
        tests.add(test("angler_hypno_ring_damages_target", 60, LairGameTests::anglerHypnoRingDamagesTarget));
        tests.add(test("orrery_leviathan_heart_spawns_and_defeats", 130, LairGameTests::orreryLeviathanHeartSpawnsAndDefeats));
        tests.add(test("orrery_leviathan_untameable_ignores_locket", 100, LairGameTests::orreryLeviathanUntameableIgnoresLocket));
        tests.add(test("orrery_maw_beam_damages_target", 80, LairGameTests::orreryMawBeamDamagesTarget));
        tests.add(test("orrery_nova_ring_damages_target", 60, LairGameTests::orreryNovaRingDamagesTarget));
        tests.add(test("victorian_dragon_tameable_defeats", 100, LairGameTests::victorianDragonTameableDefeats));
        tests.add(test("drill_hall_structure_registered", 20, LairGameTests::drillHallStructureRegistered));
        tests.add(test("opera_house_structure_registered", 20, LairGameTests::operaHouseStructureRegistered));
        tests.add(test("conservatory_structure_registered", 20, LairGameTests::conservatoryStructureRegistered));
        tests.add(test("lighthouse_structure_registered", 20, LairGameTests::lighthouseStructureRegistered));
        tests.add(test("pumpworks_structure_registered", 20, LairGameTests::pumpworksStructureRegistered));
        tests.add(test("ruined_belfry_structure_registered", 20, LairGameTests::ruinedBelfryStructureRegistered));
        tests.add(test("sunken_cathedral_structure_registered", 20, LairGameTests::sunkenCathedralStructureRegistered));
        tests.add(test("kiln_works_structure_registered", 20, LairGameTests::kilnWorksStructureRegistered));
        tests.add(test("flooded_ballroom_structure_registered", 20, LairGameTests::floodedBallroomStructureRegistered));
        tests.add(test("glass_rotunda_structure_registered", 20, LairGameTests::glassRotundaStructureRegistered));
        tests.add(test("bathysphere_station_structure_registered", 20, LairGameTests::bathysphereStationStructureRegistered));
        tests.add(test("planetarium_structure_registered", 20, LairGameTests::planetariumStructureRegistered));
        tests.add(test("forge_cavern_structure_registered", 20, LairGameTests::forgeCavernStructureRegistered));
        tests.add(test("lair_cavern_carves_and_seals", 20, LairGameTests::lairCavernCarvesAndSeals));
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

    private static List<StainedGlassMoth> aliveMoths(GameTestHelper helper) {
        return helper.getEntities(BWEntities.STAINED_GLASS_MOTH.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<ColossusMarionette> aliveColossi(GameTestHelper helper) {
        return helper.getEntities(BWEntities.COLOSSUS_MARIONETTE.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<PrimaMarionette> alivePrimas(GameTestHelper helper) {
        return helper.getEntities(BWEntities.PRIMA_MARIONETTE.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<HarlequinMarionette> aliveHarlequins(GameTestHelper helper) {
        return helper.getEntities(BWEntities.HARLEQUIN_MARIONETTE.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<ConservatoryStag> aliveStags(GameTestHelper helper) {
        return helper.getEntities(BWEntities.CONSERVATORY_STAG.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<LighthouseBastion> aliveLighthouseBastions(GameTestHelper helper) {
        return helper.getEntities(BWEntities.LIGHTHOUSE_BASTION.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<BelfryColossus> aliveBelfryColossi(GameTestHelper helper) {
        return helper.getEntities(BWEntities.BELFRY_COLOSSUS.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<CathedralColossus> aliveCathedralColossi(GameTestHelper helper) {
        return helper.getEntities(BWEntities.CATHEDRAL_COLOSSUS.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<PneumaticWyvern> alivePneumaticWyverns(GameTestHelper helper) {
        return helper.getEntities(BWEntities.PNEUMATIC_WYVERN.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<KintsugiSerpent> aliveKintsugiSerpents(GameTestHelper helper) {
        return helper.getEntities(BWEntities.KINTSUGI_SERPENT.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<ChandelierMedusa> aliveChandelierMedusas(GameTestHelper helper) {
        return helper.getEntities(BWEntities.CHANDELIER_MEDUSA.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<CupolaOrbweaver> aliveCupolaOrbweavers(GameTestHelper helper) {
        return helper.getEntities(BWEntities.CUPOLA_ORBWEAVER.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<BathysphereAngler> aliveBathysphereAnglers(GameTestHelper helper) {
        return helper.getEntities(BWEntities.BATHYSPHERE_ANGLER.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<OrreryLeviathan> aliveOrreryLeviathans(GameTestHelper helper) {
        return helper.getEntities(BWEntities.ORRERY_LEVIATHAN.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<VictorianDragon> aliveVictorianDragons(GameTestHelper helper) {
        return helper.getEntities(BWEntities.VICTORIAN_DRAGON.get()).stream().filter(LivingEntity::isAlive).toList();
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
                    helper.assertTrue(aliveVictorianDragons(helper).isEmpty(), "boss showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(40, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(heart.state().spawned(), "heart should be spawned");
                    List<VictorianDragon> bosses = aliveVictorianDragons(helper);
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
                    helper.assertTrue(aliveVictorianDragons(helper).size() == 1, "boss left before 60 s");
                })
                .thenExecuteAfter(100, () -> {
                    helper.assertFalse(heart.state().spawned(), "fight should reset after 60 s");
                    helper.assertFalse(heart.state().defeated(), "a reset isn't a defeat");
                    helper.assertTrue(aliveVictorianDragons(helper).isEmpty(), "boss should despawn into the heart");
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
                    aliveVictorianDragons(helper).getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(30, () -> {
                    leave(helper, player);
                    helper.assertTrue(aliveVictorianDragons(helper).isEmpty(), "dormant heart respawned the boss");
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
                    VictorianDragon boss = aliveVictorianDragons(helper).getFirst();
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
                    helper.assertTrue(aliveVictorianDragons(helper).size() == 1, "tamed boss should stay alive");
                })
                .thenSucceed();
    }

    private static void operaNeedsBothMarionettes(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "prima_marionette", "harlequin_marionette");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(alivePrimas(helper).size() == 1, "prima should spawn");
                    helper.assertTrue(aliveHarlequins(helper).size() == 1, "harlequin should spawn with prima");
                    alivePrimas(helper).getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(heart.state().defeated(), "opera defeated with harlequin still up");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    aliveHarlequins(helper).getFirst().kill();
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
                    BelfryColossus boss = aliveBelfryColossi(helper).getFirst();
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "untameable boss took the locket");
                    helper.assertFalse(boss.getTags().contains(BindingItem.TAMED), "untameable boss got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "untameable boss defeated by the locket");
                    helper.assertTrue(aliveBelfryColossi(helper).size() == 1, "boss should still be up");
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
                    VictorianDragon boss = aliveVictorianDragons(helper).getFirst();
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

    private static void mothHeartSpawnsMoth(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "stained_glass_moth");
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "moth heart spawned with nobody in the arena");
                    helper.assertTrue(aliveMoths(helper).isEmpty(), "moth showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(40, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(heart.state().spawned(), "moth heart should be spawned");
                    List<StainedGlassMoth> moths = aliveMoths(helper);
                    helper.assertTrue(moths.size() == 1, "expected one moth, got " + moths.size());
                    helper.assertTrue(moths.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the moth uuid");
                    helper.assertTrue(moths.getFirst().isPersistenceRequired(), "moth should be persistent");
                    helper.assertTrue(moths.getFirst().hasRestriction(), "moth should be tethered to the arena");
                })
                .thenSucceed();
    }

    private static void mothUntameableIgnoresLocket(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "stained_glass_moth");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    StainedGlassMoth moth = aliveMoths(helper).getFirst();
                    moth.setHealth(moth.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, moth, InteractionHand.MAIN_HAND).consumesAction(), "moth took the locket");
                    helper.assertFalse(moth.getTags().contains(BindingItem.TAMED), "moth got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "moth heart defeated by the locket");
                    helper.assertTrue(aliveMoths(helper).size() == 1, "moth should still be up");
                })
                .thenSucceed();
    }

    private static void mothKillDefeatsAndOpensVault(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "stained_glass_moth");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    aliveMoths(helper).getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the moth heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(75, () -> {
                    leave(helper, player);
                    helper.assertTrue(aliveMoths(helper).isEmpty(), "dormant moth heart respawned the moth");
                })
                .thenSucceed();
    }

    private static void mothPrismBeamDamagesTarget(GameTestHelper helper) {
        StainedGlassMoth moth = helper.spawnWithNoFreeWill(BWEntities.STAINED_GLASS_MOTH.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 4, 6));
        target.setNoGravity(true);
        MothPrismBeam beam = BWEntities.MOTH_PRISM_BEAM.get().create(helper.getLevel());
        helper.assertTrue(beam != null, "failed to create prism beam");
        Vec3 start = MothPrismBeam.anchorFor(moth);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
        beam.moveTo(start.x, start.y, start.z);
        beam.configure(moth, yaw, pitch, 25);
        helper.getLevel().addFreshEntity(beam);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "prism beam should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "prism beam should apply glowing");
                })
                .thenSucceed();
    }

    private static void mothTornadoLiftsAndDamagesTarget(GameTestHelper helper) {
        StainedGlassMoth moth = helper.spawnWithNoFreeWill(BWEntities.STAINED_GLASS_MOTH.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        MothTornado tornado = BWEntities.MOTH_TORNADO.get().create(helper.getLevel());
        helper.assertTrue(tornado != null, "failed to create moth tornado");
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 2.0, 5.5));
        tornado.moveTo(at.x, at.y, at.z);
        tornado.configure(moth, Vec3.ZERO, 40);
        helper.getLevel().addFreshEntity(tornado);
        float initialHealth = target.getHealth();
        double initialY = target.getY();
        boolean[] lifted = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    if (target.getY() > initialY + 0.05 || target.getDeltaMovement().y > 0.05) {
                        lifted[0] = true;
                    }
                })
                .thenExecuteAfter(10, () -> {
                    if (target.getY() > initialY + 0.05 || target.getDeltaMovement().y > 0.05) {
                        lifted[0] = true;
                    }
                    helper.assertTrue(lifted[0], "moth tornado should lift target");
                    helper.assertTrue(target.getHealth() < initialHealth, "moth tornado should damage target");
                })
                .thenSucceed();
    }

    private static void drillHallStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/colossus_marionette"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "drill hall structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "drill hall should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "drill hall should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "drill hall should exclude deep dark");
        helper.succeed();
    }

    private static void operaHouseStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/opera_house"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "opera house structure not registered");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "opera house should allow plains");
        helper.succeed();
    }

    private static void conservatoryStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/conservatory_stag"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "conservatory structure not registered");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.FOREST)), "conservatory should allow forest");
        helper.succeed();
    }

    private static void lighthouseStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/lighthouse_bastion"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "lighthouse structure not registered");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.STONY_SHORE)), "lighthouse should allow stony shore");
        helper.succeed();
    }

    private static void pumpworksStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/pneumatic_wyvern"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "pumpworks structure not registered");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.STONY_PEAKS)), "pumpworks should allow stony peaks");
        helper.succeed();
    }

    private static void ruinedBelfryStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/belfry_colossus"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "ruined belfry structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "ruined belfry should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "ruined belfry should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "ruined belfry should exclude deep dark");
        helper.succeed();
    }

    private static void sunkenCathedralStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/cathedral_colossus"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "sunken cathedral structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "sunken cathedral should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "sunken cathedral should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "sunken cathedral should exclude deep dark");
        helper.succeed();
    }

    private static void kilnWorksStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/kintsugi_serpent"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "kiln works structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "kiln works should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "kiln works should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "kiln works should exclude deep dark");
        helper.succeed();
    }

    private static void floodedBallroomStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/chandelier_medusa"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "flooded ballroom structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "flooded ballroom should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "flooded ballroom should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "flooded ballroom should exclude deep dark");
        helper.succeed();
    }

    private static void glassRotundaStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/cupola_orbweaver"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "glass rotunda structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "glass rotunda should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "glass rotunda should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "glass rotunda should exclude deep dark");
        helper.succeed();
    }

    private static void bathysphereStationStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/bathysphere_angler"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "bathysphere station structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "bathysphere station should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_OCEAN)), "bathysphere station should allow deep ocean");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "bathysphere station should exclude plains");
        helper.succeed();
    }

    private static void planetariumStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/orrery_leviathan"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "planetarium structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "planetarium should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "planetarium should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "planetarium should exclude deep dark");
        helper.succeed();
    }

    private static void forgeCavernStructureRegistered(GameTestHelper helper) {
        Registry<Structure> structures = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/victorian_dragon"));
        Structure structure = structures.get(key);
        helper.assertTrue(structure != null, "forge cavern structure not registered");
        helper.assertTrue(structure instanceof LairStructure, "forge cavern should be a LairStructure");
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "forge cavern should allow plains");
        helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(Biomes.DEEP_DARK)), "forge cavern should exclude deep dark");
        helper.succeed();
    }

    private static void lairCavernCarvesAndSeals(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(4, 4, 4));
        helper.setBlock(new BlockPos(4, 3, 4), Blocks.SAND);
        helper.setBlock(new BlockPos(4, 4, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 5, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 4, 5), Blocks.WATER);
        LairCavern cavern = LairCavern.around(3, 3, 3, 42L);
        LairCavernPiece piece = new LairCavernPiece(center.getX(), center.getY(), center.getZ(), cavern, Fluids.EMPTY, false);
        BoundingBox clampBox = BoundingBox.fromCorners(helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(7, 15, 7)));
        piece.postProcess(helper.getLevel(), helper.getLevel().structureManager(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(), clampBox, new ChunkPos(center), center);
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 4, 4));
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 5, 4));
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 4, 5));
        BlockState floor = helper.getBlockState(new BlockPos(4, 3, 4));
        helper.assertTrue(floor.is(Blocks.STONE) || floor.is(Blocks.DEEPSLATE), "cavern floor should seal sand to stone or deepslate, got " + floor);
        helper.succeed();
    }

    private static void colossusHeartSpawnsColossus(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "colossus_marionette");
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "colossus heart spawned with nobody in the arena");
                    helper.assertTrue(aliveColossi(helper).isEmpty(), "colossus showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(40, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(heart.state().spawned(), "colossus heart should be spawned");
                    List<ColossusMarionette> colossi = aliveColossi(helper);
                    helper.assertTrue(colossi.size() == 1, "expected one colossus, got " + colossi.size());
                    helper.assertTrue(colossi.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the colossus uuid");
                    helper.assertTrue(colossi.getFirst().isPersistenceRequired(), "colossus should be persistent");
                    helper.assertTrue(colossi.getFirst().hasRestriction(), "colossus should be tethered to the arena");
                })
                .thenSucceed();
    }

    private static void colossusUntameableIgnoresLocket(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "colossus_marionette");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ColossusMarionette colossus = aliveColossi(helper).getFirst();
                    colossus.setHealth(colossus.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, colossus, InteractionHand.MAIN_HAND).consumesAction(), "colossus took the locket");
                    helper.assertFalse(colossus.getTags().contains(BindingItem.TAMED), "colossus got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "colossus heart defeated by the locket");
                    helper.assertTrue(aliveColossi(helper).size() == 1, "colossus should still be up");
                })
                .thenSucceed();
    }

    private static void colossusKillDefeatsAndOpensVault(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "colossus_marionette");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    aliveColossi(helper).getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the colossus heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player);
                    helper.assertTrue(aliveColossi(helper).isEmpty(), "dormant colossus heart respawned the colossus");
                })
                .thenSucceed();
    }

    private static void conservatoryStagHeartSpawnsAndDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "conservatory_stag");
        placeVault(helper);
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "stag heart spawned with nobody in the arena");
                    helper.assertTrue(aliveStags(helper).isEmpty(), "stag showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(heart.state().spawned(), "stag heart should be spawned");
                    List<ConservatoryStag> stags = aliveStags(helper);
                    helper.assertTrue(stags.size() == 1, "expected one stag, got " + stags.size());
                    helper.assertTrue(stags.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the stag uuid");
                    helper.assertTrue(stags.getFirst().isPersistenceRequired(), "stag should be persistent");
                    helper.assertTrue(stags.getFirst().hasRestriction(), "stag should be tethered to the arena");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    stags.getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the stag heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(aliveStags(helper).isEmpty(), "dormant stag heart respawned the stag");
                })
                .thenSucceed();
    }

    private static void conservatoryStagUntameableIgnoresLocket(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "conservatory_stag");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ConservatoryStag stag = aliveStags(helper).getFirst();
                    stag.setHealth(stag.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, stag, InteractionHand.MAIN_HAND).consumesAction(), "stag took the locket");
                    helper.assertFalse(stag.getTags().contains(BindingItem.TAMED), "stag got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "stag heart defeated by the locket");
                    helper.assertTrue(aliveStags(helper).size() == 1, "stag should still be up");
                })
                .thenSucceed();
    }

    private static void lighthouseBastionTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "lighthouse_bastion");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    LighthouseBastion boss = aliveLighthouseBastions(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health bastion took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened bastion refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "bastion should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the bastion heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(aliveLighthouseBastions(helper).size() == 1, "tamed bastion should stay alive");
                })
                .thenSucceed();
    }

    private static void cathedralColossusHeartSpawnsAndDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "cathedral_colossus");
        placeVault(helper);
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "cathedral colossus heart spawned with nobody in the arena");
                    helper.assertTrue(aliveCathedralColossi(helper).isEmpty(), "cathedral colossus showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(heart.state().spawned(), "cathedral colossus heart should be spawned");
                    List<CathedralColossus> bosses = aliveCathedralColossi(helper);
                    helper.assertTrue(bosses.size() == 1, "expected one cathedral colossus, got " + bosses.size());
                    helper.assertTrue(bosses.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the cathedral colossus uuid");
                    helper.assertTrue(bosses.getFirst().isPersistenceRequired(), "cathedral colossus should be persistent");
                    helper.assertTrue(bosses.getFirst().hasRestriction(), "cathedral colossus should be tethered to the arena");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    bosses.getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the cathedral colossus heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(aliveCathedralColossi(helper).isEmpty(), "dormant cathedral colossus heart respawned the boss");
                })
                .thenSucceed();
    }

    private static void pneumaticWyvernTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "pneumatic_wyvern");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    PneumaticWyvern boss = alivePneumaticWyverns(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health wyvern took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened wyvern refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "wyvern should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the wyvern heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(alivePneumaticWyverns(helper).size() == 1, "tamed wyvern should stay alive");
                })
                .thenSucceed();
    }

    private static void pneumaticAirLanceDamagesTarget(GameTestHelper helper) {
        PneumaticWyvern wyvern = helper.spawnWithNoFreeWill(BWEntities.PNEUMATIC_WYVERN.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 4, 6));
        target.setNoGravity(true);
        PneumaticAirLance lance = BWEntities.PNEUMATIC_AIR_LANCE.get().create(helper.getLevel());
        helper.assertTrue(lance != null, "failed to create pneumatic air lance");
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 4.5, 2.5));
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
        lance.moveTo(start.x, start.y, start.z);
        lance.configure(wyvern, yaw, pitch, 12);
        helper.getLevel().addFreshEntity(lance);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(6, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "pneumatic air lance should damage target");
                })
                .thenSucceed();
    }

    private static void kintsugiSerpentHeartSpawnsAndDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "kintsugi_serpent");
        placeVault(helper);
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "kintsugi serpent heart spawned with nobody in the arena");
                    helper.assertTrue(aliveKintsugiSerpents(helper).isEmpty(), "kintsugi serpent showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(heart.state().spawned(), "kintsugi serpent heart should be spawned");
                    List<KintsugiSerpent> bosses = aliveKintsugiSerpents(helper);
                    helper.assertTrue(bosses.size() == 1, "expected one kintsugi serpent, got " + bosses.size());
                    helper.assertTrue(bosses.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the kintsugi serpent uuid");
                    helper.assertTrue(bosses.getFirst().isPersistenceRequired(), "kintsugi serpent should be persistent");
                    helper.assertTrue(bosses.getFirst().hasRestriction(), "kintsugi serpent should be tethered to the arena");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    bosses.getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the kintsugi serpent heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(aliveKintsugiSerpents(helper).isEmpty(), "dormant kintsugi serpent heart respawned the boss");
                })
                .thenSucceed();
    }

    private static void kintsugiSerpentUntameableIgnoresLocket(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "kintsugi_serpent");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    KintsugiSerpent serpent = aliveKintsugiSerpents(helper).getFirst();
                    serpent.setHealth(serpent.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, serpent, InteractionHand.MAIN_HAND).consumesAction(), "kintsugi serpent took the locket");
                    helper.assertFalse(serpent.getTags().contains(BindingItem.TAMED), "kintsugi serpent got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "kintsugi serpent heart defeated by the locket");
                    helper.assertTrue(aliveKintsugiSerpents(helper).size() == 1, "kintsugi serpent should still be up");
                })
                .thenSucceed();
    }

    private static void kintsugiKilnShardDamagesTarget(GameTestHelper helper) {
        KintsugiSerpent serpent = helper.spawnWithNoFreeWill(BWEntities.KINTSUGI_SERPENT.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 3, 5));
        target.setNoGravity(true);
        KintsugiKilnShard shard = BWEntities.KINTSUGI_KILN_SHARD.get().create(helper.getLevel());
        helper.assertTrue(shard != null, "failed to create kintsugi kiln shard");
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 3.5, 2.5));
        Vec3 vel = target.getBoundingBox().getCenter().subtract(start).normalize().scale(0.8);
        shard.moveTo(start.x, start.y, start.z);
        shard.configure(serpent, vel, 40);
        helper.getLevel().addFreshEntity(shard);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(12, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "kintsugi kiln shard should damage target");
                })
                .thenSucceed();
    }

    private static void kintsugiMoltenBeamDamagesTarget(GameTestHelper helper) {
        KintsugiSerpent serpent = helper.spawnWithNoFreeWill(BWEntities.KINTSUGI_SERPENT.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 7, 6));
        target.setNoGravity(true);
        KintsugiMoltenBeam beam = BWEntities.KINTSUGI_MOLTEN_BEAM.get().create(helper.getLevel());
        helper.assertTrue(beam != null, "failed to create kintsugi molten beam");
        Vec3 start = KintsugiMoltenBeam.anchorFor(serpent);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
        beam.moveTo(start.x, start.y, start.z);
        beam.configure(serpent, yaw, pitch, 25);
        helper.getLevel().addFreshEntity(beam);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(16, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "kintsugi molten beam should damage target");
                })
                .thenSucceed();
    }

    private static void chandelierMedusaTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "chandelier_medusa");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    ChandelierMedusa boss = aliveChandelierMedusas(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health medusa took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened medusa refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "medusa should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the medusa heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(aliveChandelierMedusas(helper).size() == 1, "tamed medusa should stay alive");
                })
                .thenSucceed();
    }

    private static void medusaNovaRingDamagesTarget(GameTestHelper helper) {
        ChandelierMedusa medusa = helper.spawnWithNoFreeWill(BWEntities.CHANDELIER_MEDUSA.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        MedusaNovaRing ring = BWEntities.MEDUSA_NOVA_RING.get().create(helper.getLevel());
        helper.assertTrue(ring != null, "failed to create medusa nova ring");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.5, 4.5));
        ring.moveTo(at.x, at.y, at.z);
        ring.configure(medusa, 18);
        helper.getLevel().addFreshEntity(ring);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(16, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "medusa nova ring should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "medusa nova ring should apply glowing");
                })
                .thenSucceed();
    }

    private static void cupolaOrbweaverTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "cupola_orbweaver");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    CupolaOrbweaver boss = aliveCupolaOrbweavers(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health orbweaver took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened orbweaver refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "orbweaver should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the orbweaver heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(aliveCupolaOrbweavers(helper).size() == 1, "tamed orbweaver should stay alive");
                })
                .thenSucceed();
    }

    private static void cupolaMoonbeamDamagesTarget(GameTestHelper helper) {
        CupolaOrbweaver orbweaver = helper.spawnWithNoFreeWill(BWEntities.CUPOLA_ORBWEAVER.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 7, 6));
        target.setNoGravity(true);
        CupolaMoonbeam beam = BWEntities.CUPOLA_MOONBEAM.get().create(helper.getLevel());
        helper.assertTrue(beam != null, "failed to create cupola moonbeam");
        Vec3 start = CupolaMoonbeam.anchorFor(orbweaver);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
        beam.moveTo(start.x, start.y, start.z);
        beam.configure(orbweaver, yaw, pitch, 25);
        helper.getLevel().addFreshEntity(beam);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(18, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "cupola moonbeam should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "cupola moonbeam should apply glowing");
                })
                .thenSucceed();
    }

    private static void bathysphereAnglerTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "bathysphere_angler");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    BathysphereAngler boss = aliveBathysphereAnglers(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health angler took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened angler refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "angler should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the angler heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(aliveBathysphereAnglers(helper).size() == 1, "tamed angler should stay alive");
                })
                .thenSucceed();
    }

    private static void anglerHypnoRingDamagesTarget(GameTestHelper helper) {
        BathysphereAngler angler = helper.spawnWithNoFreeWill(BWEntities.BATHYSPHERE_ANGLER.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        AnglerHypnoRing ring = BWEntities.ANGLER_HYPNO_RING.get().create(helper.getLevel());
        helper.assertTrue(ring != null, "failed to create angler hypno ring");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.5, 4.5));
        ring.moveTo(at.x, at.y, at.z);
        ring.configure(angler, 14);
        helper.getLevel().addFreshEntity(ring);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(12, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "angler hypno ring should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.CONFUSION), "angler hypno ring should apply confusion");
                })
                .thenSucceed();
    }

    private static void orreryLeviathanHeartSpawnsAndDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "orrery_leviathan");
        placeVault(helper);
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), "orrery leviathan heart spawned with nobody in the arena");
                    helper.assertTrue(aliveOrreryLeviathans(helper).isEmpty(), "orrery leviathan showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(heart.state().spawned(), "orrery leviathan heart should be spawned");
                    List<OrreryLeviathan> bosses = aliveOrreryLeviathans(helper);
                    helper.assertTrue(bosses.size() == 1, "expected one orrery leviathan, got " + bosses.size());
                    helper.assertTrue(bosses.getFirst().getUUID().equals(heart.state().bosses().getFirst().uuid()), "heart lost the orrery leviathan uuid");
                    helper.assertTrue(bosses.getFirst().isPersistenceRequired(), "orrery leviathan should be persistent");
                    helper.assertTrue(bosses.getFirst().hasRestriction(), "orrery leviathan should be tethered to the arena");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    bosses.getFirst().kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the orrery leviathan heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(aliveOrreryLeviathans(helper).isEmpty(), "dormant orrery leviathan heart respawned the boss");
                })
                .thenSucceed();
    }

    private static void orreryLeviathanUntameableIgnoresLocket(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "orrery_leviathan");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    OrreryLeviathan leviathan = aliveOrreryLeviathans(helper).getFirst();
                    leviathan.setHealth(leviathan.getMaxHealth() * 0.2f);
                    helper.assertFalse(locket.interactLivingEntity(tamer, leviathan, InteractionHand.MAIN_HAND).consumesAction(), "orrery leviathan took the locket");
                    helper.assertFalse(leviathan.getTags().contains(BindingItem.TAMED), "orrery leviathan got the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
                })
                .thenExecuteAfter(10, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "orrery leviathan heart defeated by the locket");
                    helper.assertTrue(aliveOrreryLeviathans(helper).size() == 1, "orrery leviathan should still be up");
                })
                .thenSucceed();
    }

    private static void orreryMawBeamDamagesTarget(GameTestHelper helper) {
        OrreryLeviathan leviathan = helper.spawnWithNoFreeWill(BWEntities.ORRERY_LEVIATHAN.get(), new BlockPos(1, 2, 1));
        leviathan.setYRot(0.0f);
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 7, 6));
        target.setNoGravity(true);
        OrreryMawBeam beam = BWEntities.ORRERY_MAW_BEAM.get().create(helper.getLevel());
        helper.assertTrue(beam != null, "failed to create orrery maw beam");
        Vec3 start = OrreryMawBeam.anchorFor(leviathan);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(start);
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
        beam.moveTo(start.x, start.y, start.z);
        beam.configure(leviathan, yaw, pitch, 25);
        helper.getLevel().addFreshEntity(beam);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(16, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "orrery maw beam should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "orrery maw beam should apply glowing");
                })
                .thenSucceed();
    }

    private static void orreryNovaRingDamagesTarget(GameTestHelper helper) {
        OrreryLeviathan leviathan = helper.spawnWithNoFreeWill(BWEntities.ORRERY_LEVIATHAN.get(), new BlockPos(1, 2, 1));
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        OrreryNovaRing ring = BWEntities.ORRERY_NOVA_RING.get().create(helper.getLevel());
        helper.assertTrue(ring != null, "failed to create orrery nova ring");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.5, 4.5));
        ring.moveTo(at.x, at.y, at.z);
        ring.configure(leviathan, 18);
        helper.getLevel().addFreshEntity(ring);
        float initialHealth = target.getHealth();
        helper.startSequence()
                .thenExecuteAfter(14, () -> {
                    helper.assertTrue(target.getHealth() < initialHealth, "orrery nova ring should damage target");
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "orrery nova ring should apply glowing");
                })
                .thenSucceed();
    }

    private static void victorianDragonTameableDefeats(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    VictorianDragon boss = aliveVictorianDragons(helper).getFirst();
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health dragon took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened dragon refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), "dragon should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the dragon heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(aliveVictorianDragons(helper).size() == 1, "tamed dragon should stay alive");
                })
                .thenSucceed();
    }
}
