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
import com.mervyn.beastwright.worldgen.SpreadPlacement;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;

public class LairGameTests {

    static final String FLOOR = "beastwright:gametest/floor";
    private static final String LAIR = "beastwright:gametest/lair";
    static final BlockPos HEART = new BlockPos(4, 1, 4);
    static final BlockPos VAULT = new BlockPos(1, 2, 6);
    private static final BoundingBox ARENA = new BoundingBox(-4, 1, -4, 3, 4, 3);
    private static final BlockPos SPAWN = new BlockPos(0, 1, 0);
    private static final int SEA_LEVEL = 20;

    private record LairCase(String structure, String template, int pieces, boolean seabed) {
    }

    private static final List<LairCase> LAIRS = List.of(
            new LairCase("bathysphere_angler", "bathysphere_station", 1, true),
            new LairCase("belfry_colossus", "ruined_belfry", 1, false),
            new LairCase("cathedral_colossus", "sunken_cathedral", 1, false),
            new LairCase("chandelier_medusa", "flooded_ballroom", 1, false),
            new LairCase("colossus_marionette", "drill_hall", 1, false),
            new LairCase("conservatory_stag", "conservatory_ruin", 1, false),
            new LairCase("cupola_orbweaver", "glass_rotunda", 1, false),
            new LairCase("kintsugi_serpent", "kiln_works", 1, false),
            new LairCase("lighthouse_bastion", "lighthouse_rock", 1, false),
            new LairCase("opera_house", "opera_house", 1, false),
            new LairCase("orrery_leviathan", "planetarium", 5, false),
            new LairCase("pneumatic_wyvern", "pumpworks_mooring", 1, false),
            new LairCase("stained_glass_moth", "glass_chapel", 1, false),
            new LairCase("victorian_dragon", "forge_cavern", 5, false)
    );

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("heart_spawns_boss_once", 100, LairGameTests::heartSpawnsBossOnce));
        tests.add(test("fight_resets_after_60s", 1400, LairGameTests::fightResetsAfter60s));
        tests.add(test("kill_defeats_and_opens_vault", 100, LairGameTests::killDefeatsAndOpensVault));
        tests.add(test("lair_chests_have_loot", 20, LairGameTests::lairChestsHaveLoot));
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
        tests.add(test("medusa_swims_fast_in_water", 60, LairGameTests::medusaSwimsFastInWater));
        tests.add(test("nova_ring_barely_shoves_graced_swimmer", 60, LairGameTests::novaRingBarelyShovesGracedSwimmer));
        tests.add(alone("flooded_arena_buffs_swimmers", 100, LairGameTests::floodedArenaBuffsSwimmers));
        tests.add(alone("dry_arena_leaves_swimmers_alone", 100, LairGameTests::dryArenaLeavesSwimmersAlone));
        tests.add(alone("defeated_flooded_lair_still_buffs", 140, LairGameTests::defeatedFloodedLairStillBuffs));
        tests.add(test("lair_buffs_keep_longer_effects", 100, LairGameTests::lairBuffsKeepLongerEffects));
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
        tests.add(test("lair_template_base_is_buried_flush", 100, LairGameTests::lairTemplateBaseIsBuriedFlush));
        tests.add(test("seabed_cavern_stops_at_sea_level", 100, LairGameTests::seabedCavernStopsAtSeaLevel));
        tests.add(test("forge_lava_stays_put", 400, helper -> lavaStaysPut(helper, "victorian_dragon", 3200)));
        tests.add(test("kiln_lava_stays_put", 400, helper -> lavaStaysPut(helper, "kintsugi_serpent", 4800)));
        tests.add(test("drill_hall_lava_stays_put", 400, helper -> lavaStaysPut(helper, "colossus_marionette", 6400)));
        tests.add(test("flooded_lairs_keep_their_water", 100, LairGameTests::floodedLairsKeepTheirWater));
        for (String lair : List.of("orrery_leviathan", "cathedral_colossus", "cupola_orbweaver", "chandelier_medusa", "kintsugi_serpent")) {
            tests.add(test("lair_" + lair + "_fits_under_plains", 100, helper -> lairFitsUnder(helper, lair, 67)));
        }
        tests.add(test("lair_belfry_colossus_fits_under_low_hills", 100, helper -> lairFitsUnder(helper, "belfry_colossus", 72)));
        tests.add(test("lair_victorian_dragon_fits_under_low_hills", 100, helper -> lairFitsUnder(helper, "victorian_dragon", 72)));
        tests.add(test("lair_rejects_low_ground", 100, LairGameTests::lairRejectsLowGround));
        tests.add(test("surface_lair_gets_footings_on_a_slope", 100, LairGameTests::surfaceLairGetsFootingsOnASlope));
        tests.add(test("surface_lair_steps_reach_the_ground", 100, LairGameTests::surfaceLairStepsReachTheGround));
        tests.add(test("surface_lair_rejects_steep_ground", 100, LairGameTests::surfaceLairRejectsSteepGround));
        tests.add(test("lighthouse_needs_a_shore", 100, LairGameTests::lighthouseNeedsAShore));
        tests.add(test("lighthouse_bastion_has_room_to_spawn", 100, LairGameTests::lighthouseBastionHasRoom));
        tests.add(test("surface_lairs_keep_clear_of_villages", 100, LairGameTests::surfaceLairsKeepClearOfVillages));
        tests.add(test("geodes_stay_out_of_lairs", 100, LairGameTests::geodesStayOutOfLairs));
        for (LairCase lair : LAIRS) {
            tests.add(test("lair_" + lair.structure() + "_generates", 100, helper -> lairGenerates(helper, lair)));
        }
        return tests;
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(Constants.MOD_ID, Constants.MOD_ID + "." + name, FLOOR, ticks, 0, true, body);
    }

    private static TestFunction alone(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(name, Constants.MOD_ID + "." + name, FLOOR, ticks, 0, true, body);
    }

    static LairHeartBlockEntity heart(GameTestHelper helper, String... bosses) {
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

    static void leave(GameTestHelper helper, ServerPlayer player) {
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

    static void placeVault(GameTestHelper helper) {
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
        LairCavernPiece piece = new LairCavernPiece(center.getX(), center.getY(), center.getZ(), cavern, Fluids.EMPTY, false, LongSets.emptySet());
        BoundingBox clampBox = BoundingBox.fromCorners(helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(7, 15, 7)));
        piece.postProcess(helper.getLevel(), helper.getLevel().structureManager(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(), clampBox, new ChunkPos(center), center);
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 4, 4));
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 5, 4));
        helper.assertBlockPresent(Blocks.CAVE_AIR, new BlockPos(4, 4, 5));
        BlockState floor = helper.getBlockState(new BlockPos(4, 3, 4));
        helper.assertTrue(floor.is(Blocks.STONE) || floor.is(Blocks.DEEPSLATE), "cavern floor should seal sand to stone or deepslate, got " + floor);
        helper.succeed();
    }

    private static ChunkGenerator flatGenerator(ResourceKey<Biome> biomeKey, ServerLevel level, FlatLayerInfo... layers) {
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biomeKey);
        FlatLevelGeneratorSettings terrain = new FlatLevelGeneratorSettings(Optional.empty(), biome, List.of())
                .withBiomeAndLayers(List.of(layers), Optional.empty(), biome);
        return new FlatLevelSource(terrain) {
            @Override
            public int getSeaLevel() {
                return SEA_LEVEL;
            }
        };
    }

    private static ChunkGenerator landGenerator(ServerLevel level) {
        return flatGenerator(Biomes.PLAINS, level, new FlatLayerInfo(190, Blocks.STONE));
    }

    private static ChunkGenerator groundGenerator(ServerLevel level, int ground) {
        return flatGenerator(Biomes.PLAINS, level, new FlatLayerInfo(ground - level.getMinBuildHeight() + 1, Blocks.STONE));
    }

    private static ChunkGenerator seabedGenerator(ServerLevel level) {
        return flatGenerator(Biomes.DEEP_OCEAN, level, new FlatLayerInfo(60, Blocks.STONE), new FlatLayerInfo(24, Blocks.WATER));
    }

    private static ChunkGenerator terrainGenerator(ServerLevel level, IntBinaryOperator ground) {
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        return new FlatLevelSource(new FlatLevelGeneratorSettings(Optional.empty(), biome, List.of())) {
            @Override
            public int getSeaLevel() {
                return SEA_LEVEL;
            }

            @Override
            public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor accessor, RandomState random) {
                return ground.applyAsInt(x, z) + 1;
            }
        };
    }

    private static ChunkGenerator shoreGenerator(GameTestHelper helper, int depth) {
        int coast = lairOrigin(helper).getMiddleBlockX();
        return terrainGenerator(helper.getLevel(), (x, z) -> x < coast ? SEA_LEVEL : SEA_LEVEL - depth);
    }

    private static ChunkPos lairOrigin(GameTestHelper helper) {
        return new ChunkPos(helper.absolutePos(BlockPos.ZERO).offset(1600, 0, 1600));
    }

    private static Structure lairStructure(ServerLevel level, String lair) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/" + lair)));
    }

    private static StructureStart generateLair(GameTestHelper helper, String lair, ChunkGenerator generator) {
        return generateLair(helper, lair, generator, lairOrigin(helper));
    }

    private static StructureStart generateLair(GameTestHelper helper, String lair, ChunkGenerator generator, ChunkPos origin) {
        ServerLevel level = helper.getLevel();
        return lairStructure(level, lair).generate(level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(),
                level.getServer().getStructureManager(), level.getSeed(), origin, 0, level, b -> true);
    }

    private static void lairGenerates(GameTestHelper helper, LairCase lair) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = lair.seabed() ? seabedGenerator(level)
                : lair.structure().equals("lighthouse_bastion") ? shoreGenerator(helper, 12)
                : landGenerator(level);
        StructureStart start = generateLair(helper, lair.structure(), generator);
        helper.assertTrue(start.isValid(), lair.structure() + " did not generate a start");
        List<StructurePiece> pieces = start.getPieces().stream().filter(p -> !(p instanceof LairCavernPiece)).toList();
        helper.assertTrue(pieces.size() == lair.pieces(), lair.structure() + " should have " + lair.pieces() + " template pieces, got " + pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            for (int j = i + 1; j < pieces.size(); j++) {
                helper.assertFalse(pieces.get(i).getBoundingBox().intersects(pieces.get(j).getBoundingBox()), lair.structure() + " pieces " + i + " and " + j + " overlap");
            }
        }
        BoundingBox template = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        Vec3i size = level.getServer().getStructureManager().get(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/" + lair.template())).orElseThrow().getSize();
        helper.assertTrue(template.getYSpan() == size.getY()
                        && Math.min(template.getXSpan(), template.getZSpan()) == Math.min(size.getX(), size.getZ())
                        && Math.max(template.getXSpan(), template.getZSpan()) == Math.max(size.getX(), size.getZ()),
                lair.structure() + " pieces span " + template.getXSpan() + "x" + template.getYSpan() + "x" + template.getZSpan() + ", template is " + size.toShortString());
        List<StructurePiece> caverns = start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).toList();
        if (lairStructure(level, lair.structure()) instanceof LairStructure) {
            helper.assertTrue(caverns.size() == 1, lair.structure() + " should have one cavern piece, got " + caverns.size());
            int floor = ((LairCavernPiece) caverns.getFirst()).floorY();
            helper.assertTrue(floor == template.minY() + 1, lair.structure() + " cavern floor " + floor + " should be one above template base " + template.minY());
        } else {
            helper.assertTrue(caverns.isEmpty(), lair.structure() + " stands on the surface and shouldn't carve a cavern");
        }
        if (lair.seabed()) {
            ChunkPos origin = lairOrigin(helper);
            int seabed = generator.getFirstOccupiedHeight(origin.getMiddleBlockX(), origin.getMiddleBlockZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
            helper.assertTrue(template.minY() == seabed - 1, lair.structure() + " template base " + template.minY() + " should be one below the seabed at " + seabed);
        }
        helper.succeed();
    }

    private static void lairFitsUnder(GameTestHelper helper, String lair, int ground) {
        ServerLevel level = helper.getLevel();
        StructureStart start = generateLair(helper, lair, groundGenerator(level, ground));
        helper.assertTrue(start.isValid(), lair + " did not generate under ground at " + ground);
        LairCavernPiece cavern = (LairCavernPiece) start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).findFirst().orElseThrow();
        int lowest = level.getMinBuildHeight() + 8;
        helper.assertTrue(cavern.floorY() >= lowest, lair + " cavern floor " + cavern.floorY() + " should be at or above " + lowest);
        int roof = cavern.getBoundingBox().maxY();
        helper.assertTrue(roof + LairStructure.SURFACE_MARGIN <= ground, lair + " cavern roof " + roof + " is too close to ground at " + ground);
        helper.succeed();
    }

    private static void lairRejectsLowGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertFalse(generateLair(helper, "victorian_dragon", groundGenerator(level, 67)).isValid(), "victorian_dragon should not fit under ground at 67");
        helper.assertFalse(generateLair(helper, "kintsugi_serpent", groundGenerator(level, 30)).isValid(), "kintsugi_serpent should not fit under ground at 30");
        helper.succeed();
    }

    private static void surfaceLairGetsFootingsOnASlope(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int middle = lairOrigin(helper).getMiddleBlockX();
        IntBinaryOperator ground = (x, z) -> 100 + Math.floorDiv(x - middle, 6);
        PoolElementStructurePiece piece = chapelOn(helper, ground);
        BoundingBox box = piece.getBoundingBox();
        int floor = box.minY();
        BlockPos door = chapelDoor(piece);
        helper.assertTrue(floor == ground.applyAsInt(door.getX(), door.getZ()), "floor " + floor + " should be level with the ground outside the door");
        int z = box.getCenter().getZ();
        BoundingBox slice = new BoundingBox(box.minX() - 4, floor - 30, z - 2, box.maxX() + 4, floor + 1, z + 2);
        placeOnGround(helper, piece, slice, ground, floor - 4);
        StructureTemplate template = level.getServer().getStructureManager().get(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/glass_chapel")).orElseThrow();
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(piece.getRotation()).setBoundingBox(slice);
        int deepest = 0;
        for (Block block : List.of(Blocks.COBBLESTONE, Blocks.POLISHED_GRANITE, Blocks.GLOWSTONE)) {
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(piece.getPosition(), settings, block)) {
                for (BlockPos pos = info.pos().below(); info.pos().getY() == floor && pos.getY() > ground.applyAsInt(pos.getX(), pos.getZ()); pos = pos.below()) {
                    helper.assertTrue(level.getBlockState(pos).isSolidRender(level, pos), "gap under the chapel at " + pos + ": " + level.getBlockState(pos));
                    deepest = Math.max(deepest, floor - pos.getY());
                }
            }
        }
        helper.assertTrue(deepest >= 3, "slope should leave part of the chapel off the ground, deepest footing is " + deepest);
        for (int x : new int[]{box.minX() - 1, box.maxX() + 1}) {
            BlockPos beside = new BlockPos(x, ground.applyAsInt(x, z) + 1, z);
            helper.assertFalse(level.getBlockState(beside).blocksMotion(), "ground beside the chapel should be left alone at " + beside);
        }
        helper.succeed();
    }

    private static void surfaceLairStepsReachTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PoolElementStructurePiece piece = chapelOn(helper, (x, z) -> 150);
        BlockPos door = chapelDoor(piece);
        Direction out = piece.getRotation().rotate(Direction.SOUTH);
        BoundingBox slice = BoundingBox.fromCorners(door.offset(-8, -10, -8), door.offset(8, 4, 8));
        placeOnGround(helper, piece, slice, (x, z) -> 147, 0);
        for (int i = 0; i < 3; i++) {
            BlockPos step = door.relative(out, i).below(i);
            BlockState state = level.getBlockState(step);
            helper.assertTrue(state.getBlock() instanceof StairBlock && state.getValue(StairBlock.FACING) == out.getOpposite(), "step " + i + " at " + step + " is " + state);
        }
        BlockPos past = door.relative(out, 3).below(2);
        helper.assertTrue(level.getBlockState(past).isAir(), "steps should stop at the ground, got " + level.getBlockState(past));
        helper.succeed();
    }

    private static PoolElementStructurePiece chapelOn(GameTestHelper helper, IntBinaryOperator ground) {
        StructureStart start = generateLair(helper, "stained_glass_moth", terrainGenerator(helper.getLevel(), ground));
        helper.assertTrue(start.isValid(), "chapel did not generate a start");
        return (PoolElementStructurePiece) start.getPieces().getFirst();
    }

    private static BlockPos chapelDoor(PoolElementStructurePiece piece) {
        return StructureTemplate.transform(new BlockPos(19, 0, 44), Mirror.NONE, piece.getRotation(), BlockPos.ZERO).offset(piece.getPosition());
    }

    private static void placeOnGround(GameTestHelper helper, PoolElementStructurePiece piece, BoundingBox slice, IntBinaryOperator ground, int water) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(slice.minX(), slice.minY(), slice.minZ(), slice.maxX(), slice.maxY(), slice.maxZ())) {
            Block block = pos.getY() <= ground.applyAsInt(pos.getX(), pos.getZ()) ? Blocks.STONE : pos.getY() <= water ? Blocks.WATER : Blocks.AIR;
            level.setBlock(pos, block.defaultBlockState(), 2);
        }
        BlockPos center = slice.getCenter();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), slice, new ChunkPos(center), center);
    }

    private static void surfaceLairRejectsSteepGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int middle = lairOrigin(helper).getMiddleBlockX();
        for (String lair : List.of("stained_glass_moth", "conservatory_stag", "opera_house", "pneumatic_wyvern")) {
            helper.assertTrue(generateLair(helper, lair, terrainGenerator(level, (x, z) -> 150)).isValid(), lair + " should stand on flat ground");
            helper.assertFalse(generateLair(helper, lair, terrainGenerator(level, (x, z) -> 150 + x - middle)).isValid(), lair + " shouldn't stand on a 45 degree slope");
        }
        helper.succeed();
    }

    private static void lighthouseNeedsAShore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(generateLair(helper, "lighthouse_bastion", shoreGenerator(helper, 12)).isValid(), "lighthouse should stand on a shore");
        helper.assertFalse(generateLair(helper, "lighthouse_bastion", shoreGenerator(helper, 40)).isValid(), "lighthouse shouldn't stand over deep water");
        helper.assertFalse(generateLair(helper, "lighthouse_bastion", terrainGenerator(level, (x, z) -> SEA_LEVEL)).isValid(), "lighthouse shouldn't stand inland");
        helper.assertFalse(generateLair(helper, "lighthouse_bastion", terrainGenerator(level, (x, z) -> SEA_LEVEL - 12)).isValid(), "lighthouse shouldn't stand in open sea");
        helper.succeed();
    }

    private static void lairTemplateBaseIsBuriedFlush(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = landGenerator(level);
        StructureStart start = generateLair(helper, "colossus_marionette", generator);
        helper.assertTrue(start.isValid(), "lair did not generate a start");
        LairCavernPiece cavern = (LairCavernPiece) start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).findFirst().orElseThrow();
        BoundingBox template = BoundingBox.encapsulatingBoxes(start.getPieces().stream().filter(p -> !(p instanceof LairCavernPiece)).map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        helper.assertTrue(cavern.floorY() == template.minY() + 1, "cavern floor " + cavern.floorY() + " should be one above template base " + template.minY());
        int x = template.minX() - 2;
        int z = (template.minZ() + template.maxZ()) / 2;
        int dx = x - (template.minX() + template.maxX() + 1) / 2;
        int dz = z - (template.minZ() + template.maxZ() + 1) / 2;
        helper.assertTrue(cavern.cavern().inside(dx, dz) && cavern.cavern().floor(dx, dz) == 0, "test column should be flat cavern floor");
        BlockPos base = new BlockPos(x, template.minY(), z);
        BoundingBox column = new BoundingBox(x, template.minY() - 3, z, x, template.minY() + 4, z);
        cavern.postProcess(level, level.structureManager(), generator, level.getRandom(), column, new ChunkPos(base), base);
        BlockState below = level.getBlockState(base);
        helper.assertTrue(below.is(Blocks.STONE) || below.is(Blocks.DEEPSLATE), "template y0 level outside the footprint should be solid, got " + below);
        helper.assertTrue(level.getBlockState(base.above()).isAir(), "level above template y0 outside the footprint should be open, got " + level.getBlockState(base.above()));
        helper.succeed();
    }

    private static void seabedCavernStopsAtSeaLevel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = seabedGenerator(level);
        StructureStart start = generateLair(helper, "bathysphere_angler", generator, new ChunkPos(helper.absolutePos(BlockPos.ZERO).offset(1600, 0, -1600)));
        helper.assertTrue(start.isValid(), "lair did not generate a start");
        LairCavernPiece cavern = (LairCavernPiece) start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).findFirst().orElseThrow();
        BlockPos center = cavern.getBoundingBox().getCenter();
        BlockPos base = new BlockPos(center.getX(), cavern.floorY(), center.getZ());
        int top = base.getY() + cavern.cavern().height();
        helper.assertTrue(base.getY() < SEA_LEVEL && top > SEA_LEVEL, "cavern " + base.getY() + ".." + top + " should cross sea level " + SEA_LEVEL);
        BlockPos iceberg = base.atY(SEA_LEVEL + 4);
        BlockPos spillAbove = iceberg.east(16);
        BlockPos spillBelow = spillAbove.atY(SEA_LEVEL - 4);
        level.setBlock(iceberg, Blocks.PACKED_ICE.defaultBlockState(), 2);
        level.setBlock(spillAbove.above(), Blocks.PACKED_ICE.defaultBlockState(), 2);
        level.setBlock(spillAbove, Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(spillBelow, Blocks.LAVA.defaultBlockState(), 2);
        cavern.postProcess(level, level.structureManager(), generator, level.getRandom(), new BoundingBox(base), new ChunkPos(base), base);
        for (int y = base.getY(); y < top; y++) {
            BlockState state = level.getBlockState(base.atY(y));
            helper.assertTrue(y < SEA_LEVEL ? state.is(Blocks.WATER) : state.isAir(), "sea level is " + SEA_LEVEL + ", got " + state + " at y " + y);
        }
        helper.assertTrue(level.getBlockState(spillAbove).isAir(), "spill above sea level should be cleared, got " + level.getBlockState(spillAbove));
        helper.assertTrue(level.getBlockState(spillBelow).is(Blocks.WATER), "spill below sea level should be water, got " + level.getBlockState(spillBelow));
        helper.succeed();
    }

    private static void floodedLairsKeepTheirWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        lairAirBecomes(helper, "bathysphere_angler", seabedGenerator(level), Blocks.WATER);
        lairAirBecomes(helper, "chandelier_medusa", landGenerator(level), Blocks.WATER);
        lairAirBecomes(helper, "colossus_marionette", landGenerator(level), Blocks.AIR);
        helper.succeed();
    }

    private static void lairAirBecomes(GameTestHelper helper, String lair, ChunkGenerator generator, Block expected) {
        ServerLevel level = helper.getLevel();
        StructureStart start = generateLair(helper, lair, generator);
        helper.assertTrue(start.isValid(), lair + " did not generate a start");
        LairCavernPiece cavern = (LairCavernPiece) start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).findFirst().orElseThrow();
        PoolElementStructurePiece piece = (PoolElementStructurePiece) start.getPieces().stream().filter(p -> p instanceof PoolElementStructurePiece).findFirst().orElseThrow();
        BlockPos center = piece.getBoundingBox().getCenter().atY(cavern.floorY());
        BoundingBox slice = BoundingBox.fromCorners(center.offset(-8, 0, -8), center.offset(8, 11, 8));
        for (StructurePiece part : List.of(cavern, piece)) {
            part.postProcess(level, level.structureManager(), generator, level.getRandom(), slice, new ChunkPos(center), center);
        }
        String template = LAIRS.stream().filter(l -> l.structure().equals(lair)).findFirst().orElseThrow().template();
        List<StructureTemplate.StructureBlockInfo> air = level.getServer().getStructureManager().get(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/" + template)).orElseThrow()
                .filterBlocks(piece.getPosition(), new StructurePlaceSettings().setRotation(piece.getRotation()).setBoundingBox(slice), Blocks.AIR);
        helper.assertFalse(air.isEmpty(), lair + " template has no air in the slice");
        for (StructureTemplate.StructureBlockInfo info : air) {
            BlockState state = level.getBlockState(info.pos());
            helper.assertTrue(state.is(expected), lair + " should have " + expected + " at template air " + info.pos() + ", got " + state);
        }
        for (BlockPos pos : BlockPos.betweenClosed(slice.minX(), slice.minY(), slice.minZ(), slice.maxX(), slice.maxY(), slice.maxZ())) {
            BlockState state = level.getBlockState(pos);
            helper.assertTrue(!state.hasProperty(BlockStateProperties.WATERLOGGED) || state.getValue(BlockStateProperties.WATERLOGGED) == (expected == Blocks.WATER),
                    lair + " has the wrong waterlogging at " + pos + ": " + state);
        }
    }

    private static void lavaStaysPut(GameTestHelper helper, String lair, int away) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = landGenerator(level);
        StructureStart start = generateLair(helper, lair, generator, new ChunkPos(helper.absolutePos(BlockPos.ZERO).offset(-away, 0, away)));
        helper.assertTrue(start.isValid(), lair + " did not generate a start");
        Set<BlockPos> lava = new HashSet<>();
        List<PoolElementStructurePiece> parts = start.getPieces().stream().filter(p -> p instanceof PoolElementStructurePiece).map(p -> (PoolElementStructurePiece) p).toList();
        for (PoolElementStructurePiece part : parts) {
            level.getServer().getStructureManager().get(templateOf(level, part)).orElseThrow()
                    .filterBlocks(part.getPosition(), new StructurePlaceSettings().setRotation(part.getRotation()), Blocks.LAVA)
                    .forEach(info -> lava.add(info.pos().immutable()));
        }
        helper.assertFalse(lava.isEmpty(), lair + " has no lava");
        BoundingBox box = BoundingBox.encapsulatingBoxes(parts.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow().inflatedBy(1);
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())), new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).toList();
        chunks.forEach(c -> level.setChunkForced(c.x, c.z, true));
        chunks.forEach(c -> start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
                new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c));
        lava.forEach(pos -> level.scheduleTick(pos, Fluids.LAVA, 1));
        helper.startSequence()
                .thenExecuteAfter(200, () -> {
                    for (BlockPos pos : lava) {
                        helper.assertTrue(level.getFluidState(pos).isSourceOfType(Fluids.LAVA), lair + " lost its lava at " + pos + ", got " + level.getBlockState(pos));
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                        helper.assertFalse(!lava.contains(pos) && level.getFluidState(pos).is(FluidTags.LAVA), lair + " lava leaked to " + pos);
                    }
                    chunks.forEach(c -> level.setChunkForced(c.x, c.z, false));
                })
                .thenSucceed();
    }

    private static ResourceLocation templateOf(ServerLevel level, PoolElementStructurePiece part) {
        CompoundTag element = (CompoundTag) StructurePoolElement.CODEC
                .encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), part.getElement()).getOrThrow();
        return ResourceLocation.parse(element.getString("location"));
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

    private static void surfaceLairsKeepClearOfVillages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        var sets = registries.registryOrThrow(Registries.STRUCTURE_SET);
        Holder<StructureSet> villages = sets.getHolderOrThrow(BuiltinStructureSets.VILLAGES);
        long seed = 12345;
        ChunkGeneratorStructureState state = ChunkGeneratorStructureState.createForNormal(level.getChunkSource().randomState(), seed,
                MultiNoiseBiomeSource.createFromPreset(registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                        .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD)),
                registries.lookupOrThrow(Registries.STRUCTURE_SET));
        for (String lair : List.of("stained_glass_moth", "conservatory_stag", "opera_house")) {
            SpreadPlacement placement = (SpreadPlacement) sets.get(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/" + lair)).placement();
            int near = 0;
            int kept = 0;
            for (int x = -10; x < 10; x++) {
                for (int z = -10; z < 10; z++) {
                    ChunkPos spot = placement.getPotentialStructureChunk(seed, x * placement.spacing(), z * placement.spacing());
                    boolean allowed = placement.applyInteractionsWithOtherStructures(state, spot.x, spot.z);
                    if (state.hasStructureChunkInRange(villages, spot.x, spot.z, 7)) {
                        near++;
                        helper.assertFalse(allowed, lair + " allowed at " + spot + " within 7 chunks of a village");
                    } else if (allowed) {
                        kept++;
                    }
                }
            }
            helper.assertTrue(near > 0 && kept > 0, lair + " had " + near + " spots near villages and kept " + kept);
        }
        helper.succeed();
    }

    private static void geodesStayOutOfLairs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkGenerator generator = landGenerator(level);
        StructureStart start = generateLair(helper, "orrery_leviathan", generator, new ChunkPos(helper.absolutePos(BlockPos.ZERO).offset(-8000, 0, 8000)));
        helper.assertTrue(start.isValid(), "planetarium did not generate a start");
        BoundingBox box = start.getBoundingBox();
        for (ChunkPos c : ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())), new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).toList()) {
            LevelChunk chunk = level.getChunk(c.x, c.z);
            chunk.setStartForStructure(start.getStructure(), c.equals(start.getChunkPos()) ? start : StructureStart.INVALID_START);
            chunk.addReferenceForStructure(start.getStructure(), start.getChunkPos().toLong());
            start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
                    new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c);
        }
        level.getChunk(start.getChunkPos().x, start.getChunkPos().z).setStartForStructure(start.getStructure(), start);
        LairCavernPiece cavern = (LairCavernPiece) start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).findFirst().orElseThrow();
        BoundingBox template = BoundingBox.encapsulatingBoxes(start.getPieces().stream().filter(p -> !(p instanceof LairCavernPiece)).map(StructurePiece::getBoundingBox).toList()).orElseThrow();

        BlockPos under = template.getCenter().atY(cavern.floorY() - 9).offset(-5, 0, -5);
        fillAir(level, under);
        Map<BlockPos, BlockState> before = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(under.offset(-16, -16, -16), under.offset(16, 16, 16))) {
            if (cavern.getBoundingBox().isInside(pos)) {
                before.put(pos.immutable(), level.getBlockState(pos));
            }
        }
        boolean inWorldgen = placeGeodeAsWorldgen(level, under);
        boolean placed = placeGeode(level, under);
        before.forEach((pos, state) -> helper.assertTrue(level.getBlockState(pos) == state, "geode changed the lair at " + pos + " from " + state + " to " + level.getBlockState(pos)));
        helper.assertFalse(placed, "geode under the planetarium should give up");
        helper.assertFalse(inWorldgen, "geode under the planetarium should give up during worldgen");

        ChunkPos edge = new ChunkPos(start.getChunkPos().x + 8, start.getChunkPos().z);
        level.getChunk(edge.x, edge.z).addReferenceForStructure(start.getStructure(), start.getChunkPos().toLong());
        helper.assertFalse(placeGeodeAsWorldgen(level, new ChunkPos(edge.x + 1, edge.z).getMiddleBlockPosition(under.getY())), "geode next to a lair that starts out of reach should give up");

        BlockPos away = new BlockPos(cavern.getBoundingBox().maxX() + 80, under.getY(), under.getZ());
        fillAir(level, away);
        helper.assertTrue(placeGeode(level, away), "geode far from any lair should generate");
        helper.assertTrue(BlockPos.betweenClosedStream(away.offset(-16, -16, -16), away.offset(16, 16, 16))
                .anyMatch(pos -> level.getBlockState(pos).is(Blocks.BUDDING_AMETHYST)), "far geode left no amethyst");
        helper.succeed();
    }

    private static void fillAir(ServerLevel level, BlockPos corner) {
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(7, 7, 7))) {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
        }
    }

    private static boolean placeGeode(WorldGenLevel level, BlockPos origin) {
        return level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(CaveFeatures.AMETHYST_GEODE)
                .place(level, level.getLevel().getChunkSource().getGenerator(), RandomSource.create(7), origin);
    }

    private static boolean placeGeodeAsWorldgen(ServerLevel level, BlockPos origin) {
        ChunkPos center = new ChunkPos(origin);
        ChunkPos.rangeClosed(center, 8).forEach(c -> level.getChunk(c.x, c.z));
        ChunkMap chunks = level.getChunkSource().chunkMap;
        StaticCache2D<GenerationChunkHolder> cache = StaticCache2D.create(center.x, center.z, 8, (x, z) -> chunks.acquireGeneration(ChunkPos.asLong(x, z)));
        try {
            return placeGeode(new WorldGenRegion(level, cache, ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES), level.getChunk(center.x, center.z)), origin);
        } finally {
            cache.forEach(chunks::releaseGeneration);
        }
    }

    private static void lighthouseBastionHasRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/lighthouse_rock")).orElseThrow();
        BlockPos at = helper.absolutePos(BlockPos.ZERO).offset(-1600, 0, 1600);
        StructurePlaceSettings settings = new StructurePlaceSettings();
        template.placeInWorld(level, at, at, settings, level.random, Block.UPDATE_CLIENTS);
        BlockPos pos = template.filterBlocks(at, settings, BWBlocks.LAIR_HEART.get()).getFirst().pos();
        LairHeartBlockEntity heart = (LairHeartBlockEntity) level.getBlockEntity(pos);
        Vec3 spawn = Vec3.atBottomCenterOf(pos.offset(heart.state().spawn(Rotation.NONE)));
        AABB core = BWEntities.LIGHTHOUSE_BASTION.get().getDimensions().makeBoundingBox(spawn);
        helper.assertTrue(level.noCollision(core), "no room for the bastion at " + spawn.subtract(Vec3.atLowerCornerOf(at)));
        level.removeBlock(pos, false);
        helper.succeed();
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

    private static void pool(GameTestHelper helper, int top) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, top, 8)) {
            boolean wall = pos.getX() == 0 || pos.getX() == 8 || pos.getZ() == 0 || pos.getZ() == 8;
            if (!pos.equals(HEART)) {
                helper.setBlock(pos, wall || pos.getY() == 1 ? Blocks.GLASS : Blocks.WATER);
            }
        }
    }

    private static ServerPlayer swim(GameTestHelper helper) {
        ServerPlayer player = enter(helper);
        player.doTick();
        helper.assertTrue(player.isInWater(), "player should start in water");
        return player;
    }

    private static void assertSwimBuffs(GameTestHelper helper, ServerPlayer player, boolean expected) {
        helper.assertTrue(player.hasEffect(MobEffects.WATER_BREATHING) == expected, "water breathing should be " + expected);
        helper.assertTrue(player.hasEffect(MobEffects.DOLPHINS_GRACE) == expected, "dolphin's grace should be " + expected);
    }

    private static void medusaSwimsFastInWater(GameTestHelper helper) {
        pool(helper, 9);
        ChandelierMedusa medusa = helper.spawn(BWEntities.CHANDELIER_MEDUSA.get(), new BlockPos(2, 2, 4));
        Vec3 start = medusa.position();
        Vec3 goal = helper.absoluteVec(new Vec3(40.0, 2.5, 4.5));
        helper.onEachTick(() -> medusa.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1.0));
        helper.startSequence()
                .thenExecuteAfter(24, () -> {
                    double swum = medusa.position().subtract(start).horizontalDistance();
                    helper.assertTrue(swum > 2.5, "medusa only swam " + swum + " blocks in 24 ticks");
                })
                .thenSucceed();
    }

    private static void novaRingBarelyShovesGracedSwimmer(GameTestHelper helper) {
        pool(helper, 4);
        Pig target = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        target.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 200));
        MedusaNovaRing ring = BWEntities.MEDUSA_NOVA_RING.get().create(helper.getLevel());
        helper.assertTrue(ring != null, "failed to create medusa nova ring");
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.5, 4.5));
        ring.moveTo(at.x, at.y, at.z);
        ring.configure(null, 18);
        helper.getLevel().addFreshEntity(ring);
        double[] shove = new double[1];
        helper.onEachTick(() -> shove[0] = Math.max(shove[0], target.getDeltaMovement().horizontalDistance()));
        helper.startSequence()
                .thenExecuteAfter(16, () -> {
                    helper.assertTrue(target.hasEffect(MobEffects.GLOWING), "medusa nova ring should hit the swimmer");
                    helper.assertTrue(shove[0] > 0.0 && shove[0] < 0.8, "graced swimmer got shoved at " + shove[0]);
                })
                .thenSucceed();
    }

    private static void floodedArenaBuffsSwimmers(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "chandelier_medusa");
        pool(helper, 4);
        ServerPlayer player = swim(helper);
        helper.startSequence()
                .thenExecuteAfter(LairHeartBlockEntity.BUFF_INTERVAL + 5, () -> {
                    leave(helper, player);
                    helper.assertFalse(heart.state().defeated(), "lair shouldn't be defeated yet");
                    assertSwimBuffs(helper, player, true);
                })
                .thenSucceed();
    }

    private static void dryArenaLeavesSwimmersAlone(GameTestHelper helper) {
        heart(helper, "victorian_dragon");
        for (BlockPos pos : List.of(new BlockPos(0, 2, 1), new BlockPos(2, 2, 1), new BlockPos(1, 2, 0), new BlockPos(1, 2, 2))) {
            helper.setBlock(pos, Blocks.GLASS);
        }
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.WATER);
        ServerPlayer player = swim(helper);
        helper.startSequence()
                .thenExecuteAfter(LairHeartBlockEntity.BUFF_INTERVAL + 5, () -> {
                    leave(helper, player);
                    assertSwimBuffs(helper, player, false);
                })
                .thenSucceed();
    }

    private static void defeatedFloodedLairStillBuffs(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "chandelier_medusa");
        pool(helper, 4);
        ServerPlayer player = swim(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> aliveChandelierMedusas(helper).getFirst().kill())
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the medusa heart");
                    player.removeAllEffects();
                })
                .thenExecuteAfter(LairHeartBlockEntity.BUFF_INTERVAL + 5, () -> {
                    leave(helper, player);
                    assertSwimBuffs(helper, player, true);
                })
                .thenSucceed();
    }

    private static void lairBuffsKeepLongerEffects(GameTestHelper helper) {
        heart(helper, "chandelier_medusa");
        pool(helper, 4);
        ServerPlayer player = swim(helper);
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 3600));
        helper.startSequence()
                .thenExecuteAfter(LairHeartBlockEntity.BUFF_INTERVAL + 5, () -> {
                    leave(helper, player);
                    MobEffectInstance breathing = player.getEffect(MobEffects.WATER_BREATHING);
                    helper.assertTrue(breathing.getDuration() > LairHeartBlockEntity.BUFF_TICKS && breathing.isVisible(), "lair replaced a longer potion with " + breathing);
                    helper.assertTrue(player.hasEffect(MobEffects.DOLPHINS_GRACE), "dolphin's grace should still be added");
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

    private static void lairChestsHaveLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        for (String lair : List.of("belfry_colossus", "colossus_marionette", "kintsugi_serpent", "lighthouse_rock", "pumpworks_mooring", "victorian_dragon")) {
            LootTable table = level.getServer().reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/" + lair + "/chest")));
            for (int i = 0; i < 20; i++) {
                helper.assertFalse(table.getRandomItems(params).isEmpty(), lair + " chest came up empty");
            }
        }
        helper.succeed();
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
