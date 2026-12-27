package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.block.RewardVaultBlock;
import com.mervyn.beastwright.block.RewardVaultBlockEntity;
import com.mervyn.beastwright.entity.AnglerHypnoRing;
import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mervyn.beastwright.entity.BossFlight;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.CupolaMoonbeam;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mervyn.beastwright.entity.KintsugiKilnShard;
import com.mervyn.beastwright.entity.KintsugiMoltenBeam;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mervyn.beastwright.entity.LairBoss;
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
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import com.mervyn.beastwright.registry.BWMaps;
import com.mervyn.beastwright.worldgen.ConfiguredLair;
import com.mervyn.beastwright.worldgen.LairCavern;
import com.mervyn.beastwright.worldgen.LairCavernPiece;
import com.mervyn.beastwright.worldgen.LairStructure;
import com.mervyn.beastwright.worldgen.MothNightSpawner;
import com.mervyn.beastwright.worldgen.SpreadPlacement;
import com.mervyn.beastwright.worldgen.SurfaceLairStructure;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LightLayer;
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
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;

public class LairGameTests {

    static final String FLOOR = "beastwright:gametest/floor";
    private static final String LAIR = "beastwright:gametest/lair";
    static final BlockPos HEART = new BlockPos(4, 1, 4);
    static final BlockPos VAULT = new BlockPos(1, 2, 6);
    private static final BoundingBox ARENA = new BoundingBox(-4, 1, -4, 3, 4, 3);
    private static final BlockPos SPAWN = new BlockPos(0, 1, 0);
    private static final int SEA_LEVEL = 20;

    private record LairCase(String structure, String template, int pieces, boolean seabed, ResourceKey<Biome> biome) {
    }

    private static final List<LairCase> LAIRS = List.of(
            new LairCase("bathysphere_angler", "bathysphere_station", 1, true, Biomes.DEEP_OCEAN),
            new LairCase("belfry_colossus", "ruined_belfry", 1, false, Biomes.PLAINS),
            new LairCase("cathedral_colossus", "sunken_cathedral", 1, false, Biomes.PLAINS),
            new LairCase("chandelier_medusa", "flooded_ballroom", 1, false, Biomes.PLAINS),
            new LairCase("colossus_marionette", "drill_hall", 1, false, Biomes.PLAINS),
            new LairCase("conservatory_stag", "conservatory_ruin", 1, false, Biomes.FOREST),
            new LairCase("cupola_orbweaver", "glass_rotunda", 1, false, Biomes.PLAINS),
            new LairCase("kintsugi_serpent", "kiln_works", 1, false, Biomes.PLAINS),
            new LairCase("lighthouse_bastion", "lighthouse_rock", 1, false, Biomes.STONY_SHORE),
            new LairCase("opera_house", "opera_house", 1, false, Biomes.PLAINS),
            new LairCase("orrery_leviathan", "planetarium", 5, false, Biomes.PLAINS),
            new LairCase("pneumatic_wyvern", "pumpworks_mooring", 1, false, Biomes.STONY_PEAKS),
            new LairCase("stained_glass_moth", "glass_chapel", 1, false, Biomes.DARK_FOREST),
            new LairCase("victorian_dragon", "forge_cavern", 5, false, Biomes.PLAINS)
    );

    private static final List<String> TAMEABLE = List.of("bathysphere_angler", "chandelier_medusa", "conservatory_stag", "cupola_orbweaver", "lighthouse_bastion", "pneumatic_wyvern", "victorian_dragon");
    private static final List<String> UNTAMEABLE = List.of("belfry_colossus", "cathedral_colossus", "colossus_marionette", "kintsugi_serpent", "orrery_leviathan", "stained_glass_moth");

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("heart_spawns_boss_once", 100, LairGameTests::heartSpawnsBossOnce));
        tests.add(test("fight_resets_after_60s", 1400, LairGameTests::fightResetsAfter60s));
        tests.add(test("kill_defeats_and_opens_vault", 100, LairGameTests::killDefeatsAndOpensVault));
        tests.add(test("every_loot_table_gives_something", 20, LairGameTests::everyLootTableGivesSomething));
        tests.add(test("flying_bosses_take_vanilla_paths", 40, LairGameTests::flyingBossesTakeVanillaPaths));
        tests.add(test("lair_maps_are_sold_and_in_chests", 20, LairGameTests::lairMapsAreSoldAndInChests));
        tests.add(test("sealed_vault_stays_shut", 100, LairGameTests::sealedVaultStaysShut));
        tests.add(alone("wild_moth_comes_to_lights_at_night", 4000, LairGameTests::wildMothComesToLightsAtNight));
        tests.add(test("every_lair_is_registered", 20, LairGameTests::everyLairIsRegistered));
        tests.add(test("only_tameable_bosses_take_the_locket", 20, LairGameTests::onlyTameableBossesTakeTheLocket));
        for (String boss : TAMEABLE) {
            tests.add(test(boss + "_tame_defeats", 100, helper -> tameDefeats(helper, boss)));
        }
        for (String boss : UNTAMEABLE) {
            tests.add(test(boss + "_spawns_and_defeats", 130, helper -> spawnsAndDefeats(helper, boss)));
        }
        tests.add(test("opera_needs_both_marionettes", 100, LairGameTests::operaNeedsBothMarionettes));
        tests.add(test("untameable_ignores_binding", 100, LairGameTests::untameableIgnoresBinding));
        tests.add(new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".rotated_lair_turns_the_arena", LAIR, Rotation.CLOCKWISE_90, 100, 0, true, boxed(LairGameTests::rotatedLairTurnsTheArena)));
        tests.add(test("moth_prism_beam_damages_target", 100, LairGameTests::mothPrismBeamDamagesTarget));
        tests.add(test("moth_tornado_lifts_and_damages_target", 100, LairGameTests::mothTornadoLiftsAndDamagesTarget));
        tests.add(test("pneumatic_air_lance_damages_target", 60, LairGameTests::pneumaticAirLanceDamagesTarget));
        tests.add(test("kintsugi_kiln_shard_damages_target", 60, LairGameTests::kintsugiKilnShardDamagesTarget));
        tests.add(test("kintsugi_molten_beam_damages_target", 80, LairGameTests::kintsugiMoltenBeamDamagesTarget));
        tests.add(test("medusa_nova_ring_damages_target", 60, LairGameTests::medusaNovaRingDamagesTarget));
        tests.add(test("medusa_swims_fast_in_water", 60, LairGameTests::medusaSwimsFastInWater));
        tests.add(test("nova_ring_barely_shoves_graced_swimmer", 60, LairGameTests::novaRingBarelyShovesGracedSwimmer));
        tests.add(alone("flooded_arena_buffs_swimmers", 100, LairGameTests::floodedArenaBuffsSwimmers));
        tests.add(alone("dry_arena_leaves_swimmers_alone", 100, LairGameTests::dryArenaLeavesSwimmersAlone));
        tests.add(alone("defeated_flooded_lair_still_buffs", 140, LairGameTests::defeatedFloodedLairStillBuffs));
        tests.add(test("lair_buffs_keep_longer_effects", 100, LairGameTests::lairBuffsKeepLongerEffects));
        tests.add(test("cupola_moonbeam_damages_target", 80, LairGameTests::cupolaMoonbeamDamagesTarget));
        tests.add(test("angler_hypno_ring_damages_target", 60, LairGameTests::anglerHypnoRingDamagesTarget));
        tests.add(test("orrery_maw_beam_damages_target", 80, LairGameTests::orreryMawBeamDamagesTarget));
        tests.add(test("orrery_nova_ring_damages_target", 60, LairGameTests::orreryNovaRingDamagesTarget));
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
        tests.add(test("other_mods_leave_bosses_and_lairs_alone", 20, LairGameTests::otherModsLeaveBossesAndLairsAlone));
        tests.add(alone("config_sets_boss_strength", 20, LairGameTests::configSetsBossStrength));
        tests.add(alone("config_sets_health_per_player", 20, LairGameTests::configSetsHealthPerPlayer));
        tests.add(alone("config_sets_lair_reset", 40, LairGameTests::configSetsLairReset));
        tests.add(alone("config_sets_lair_placement", 100, LairGameTests::configSetsLairPlacement));
        tests.add(test("biome_tags_of_the_loader_exist", 20, LairGameTests::loaderBiomeTagsExist));
        tests.add(test("every_boss_has_a_spawn_egg", 60, LairGameTests::everyBossHasASpawnEgg));
        for (LairCase lair : LAIRS) {
            tests.add(test("lair_" + lair.structure() + "_generates", 100, helper -> lairGenerates(helper, lair)));
        }
        return PickedTests.of(tests);
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(Constants.MOD_ID, Constants.MOD_ID + "." + name, FLOOR, ticks, 0, true, boxed(body));
    }

    private static TestFunction alone(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction(name, Constants.MOD_ID + "." + name, FLOOR, ticks, 0, true, boxed(body));
    }

    // 1.21 puts these barriers round every test by itself, and without them a boss walks off into the next test
    private static Consumer<GameTestHelper> boxed(Consumer<GameTestHelper> body) {
        return helper -> {
            ServerLevel level = helper.getLevel();
            TameGameTests.tidy(level);
            BoundingBox inside = inside(helper);
            BoundingBox walls = inside.inflatedBy(1);
            for (BlockPos pos : BlockPos.betweenClosed(walls.minX(), inside.minY(), walls.minZ(), walls.maxX(), walls.maxY(), walls.maxZ())) {
                if (!inside.isInside(pos)) {
                    level.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
                }
            }
            ready(helper);
            body.accept(helper);
        };
    }

    private static BoundingBox inside(GameTestHelper helper) {
        return StructureUtils.getStructureBoundingBox((StructureBlockEntity) helper.getBlockEntity(BlockPos.ZERO)).moved(0, 1, 0);
    }

    static void ready(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false, level.getServer());
        BoundingBox inside = inside(helper);
        ChunkPos.rangeClosed(new ChunkPos(new BlockPos(inside.minX(), 0, inside.minZ())), new ChunkPos(new BlockPos(inside.maxX(), 0, inside.maxZ()))).forEach(chunk -> {
            while (!level.isPositionEntityTicking(chunk.getWorldPosition())) {
                level.getChunkSource().pollTask();
            }
        });
    }

    private static void sweep(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(Entity.class, AABB.of(inside(helper)).inflate(1.0), e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    private static <T extends Entity> List<T> present(GameTestHelper helper, EntityType<T> type) {
        return helper.getLevel().getEntities(type, AABB.of(inside(helper)), Entity::isAlive);
    }

    private static List<LairBoss> alive(GameTestHelper helper, String boss) {
        return present(helper, BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(Constants.MOD_ID, boss))).stream()
                .map(LairBoss.class::cast).filter(LivingEntity::isAlive).toList();
    }

    static List<LairBoss> everyBoss(GameTestHelper helper) {
        List<LairBoss> bosses = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (EntityType.getKey(type).getNamespace().equals(Constants.MOD_ID) && type.create(helper.getLevel()) instanceof LairBoss boss) {
                bosses.add(boss);
            }
        }
        helper.assertTrue(bosses.size() > TAMEABLE.size() + UNTAMEABLE.size(), "only found " + bosses.size() + " bosses");
        return bosses;
    }

    private static BWConfig strength(BWConfig.Strength all, float perPlayer, Map<ResourceLocation, BWConfig.Strength> bosses) {
        BWConfig was = BWConfig.get();
        return new BWConfig(all, perPlayer, bosses, was.tameAtHealth(), was.repairMinutes(), was.lairResetSeconds(), was.lairSpacing(), was.maxOfEachLair(), was.lairs(),
                was.wildMothDimensions(), was.wildMothNights(), was.surfaceLairMapPrice(), was.undergroundLairMapPrice(), was.tamedBossesTravel(), was.wanderDistance());
    }

    static BWConfig taming(float atHealth, int repairMinutes, int resetSeconds) {
        BWConfig was = BWConfig.get();
        return new BWConfig(was.bossStrength(), was.healthPerExtraPlayer(), was.bosses(), atHealth, repairMinutes, resetSeconds, was.lairSpacing(), was.maxOfEachLair(), was.lairs(),
                was.wildMothDimensions(), was.wildMothNights(), was.surfaceLairMapPrice(), was.undergroundLairMapPrice(), was.tamedBossesTravel(), was.wanderDistance());
    }

    private static float lost(LivingEntity target, DamageSource source, float amount) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        target.hurt(source, amount);
        return target.getMaxHealth() - target.getHealth();
    }

    private static void near(GameTestHelper helper, float expected, float got, String what) {
        helper.assertTrue(Math.abs(expected - got) < 0.01f, what + " should be " + expected + ", got " + got);
    }

    private static void configSetsBossStrength(GameTestHelper helper) {
        BWConfig was = BWConfig.get();
        IronGolem golem = EntityType.IRON_GOLEM.create(helper.getLevel());
        DamageSource plain = helper.getLevel().damageSources().magic();
        ResourceLocation dragon = new ResourceLocation(Constants.MOD_ID, "victorian_dragon");
        try {
            for (LairBoss boss : everyBoss(helper)) {
                BWConfig.use(was);
                String name = boss.getType().toString();
                float own = EntityType.getKey(boss.getType()).equals(dragon) ? 2.0f : 1.0f;
                DamageSource hit = helper.getLevel().damageSources().mobAttack(boss);
                int armour = boss.getArmorValue();
                float taken = lost(boss, plain, 8.0f);
                float dealt = lost(golem, hit, 8.0f);
                helper.assertTrue(taken > 0.0f && dealt > 0.0f, name + " took " + taken + " and dealt " + dealt);

                BWConfig.use(strength(new BWConfig.Strength(4.0f, 2.0f, 3.0f), 0.0f, Map.of(dragon, new BWConfig.Strength(2.0f, 2.0f, 2.0f))));
                near(helper, taken / 4.0f / own, lost(boss, plain, 8.0f), name + " health lost");
                near(helper, dealt * 2.0f * own, lost(golem, hit, 8.0f), name + " damage");
                near(helper, armour * 3.0f * own, boss.getArmorValue(), name + " armour");
                BWConfig.use(strength(new BWConfig.Strength(0.5f, 0.0f, 0.0f), 0.0f, Map.of()));
                near(helper, taken * 2.0f, lost(boss, plain, 8.0f), name + " health lost when weak");
                near(helper, 0.0f, lost(golem, hit, 8.0f), name + " damage when harmless");

                BWConfig.use(strength(new BWConfig.Strength(4.0f, 2.0f, 3.0f), 0.0f, Map.of()));
                boss.addTag(BindingItem.TAMED);
                near(helper, taken, lost(boss, plain, 8.0f), name + " health lost when tamed");
                near(helper, dealt, lost(golem, hit, 8.0f), name + " damage when tamed");
                near(helper, armour, boss.getArmorValue(), name + " armour when tamed");
            }
        } finally {
            BWConfig.use(was);
        }
        helper.succeed();
    }

    private static void configSetsHealthPerPlayer(GameTestHelper helper) {
        BWConfig was = BWConfig.get();
        LairBoss boss = BWEntities.VICTORIAN_DRAGON.get().create(helper.getLevel());
        boss.setPos(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        DamageSource plain = helper.getLevel().damageSources().magic();
        ServerPlayer first = enter(helper);
        ServerPlayer second = enter(helper);
        ServerPlayer third = enter(helper);
        try {
            float taken = lost(boss, plain, 9.0f);
            BWConfig.use(strength(was.bossStrength(), 0.5f, was.bosses()));
            near(helper, taken / 2.0f, lost(boss, plain, 9.0f), "health lost with three players");
            third.setHealth(0.0f);
            near(helper, taken / 1.5f, lost(boss, plain, 9.0f), "health lost with one player dead");
            second.moveTo(first.position().add(1000.0, 0.0, 0.0));
            near(helper, taken, lost(boss, plain, 9.0f), "health lost with the others away");
        } finally {
            BWConfig.use(was);
            List.of(first, second, third).forEach(player -> leave(helper, player));
        }
        helper.succeed();
    }

    private static void configSetsLairReset(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().spawned(), "heart should be spawned");
                    leave(helper, player);
                    BWConfig was = BWConfig.get();
                    BWConfig.use(taming(was.tameAtHealth(), was.repairMinutes(), 5));
                    try {
                        for (int i = 0; i < 99; i++) {
                            LairHeartBlockEntity.tick(helper.getLevel(), heart.getBlockPos(), heart.getBlockState(), heart);
                        }
                        helper.assertTrue(heart.state().returning() < 0, "boss went home before 5 s");
                        LairHeartBlockEntity.tick(helper.getLevel(), heart.getBlockPos(), heart.getBlockState(), heart);
                        helper.assertTrue(heart.state().returning() >= 0, "boss should go home after 5 s");
                    } finally {
                        BWConfig.use(was);
                        aliveVictorianDragons(helper).forEach(Entity::discard);
                    }
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void configSetsLairPlacement(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BWConfig was = BWConfig.get();
        ResourceLocation chapel = new ResourceLocation(Constants.MOD_ID, "lair/stained_glass_moth");
        ResourceLocation opera = new ResourceLocation(Constants.MOD_ID, "lair/opera_house");
        Registry<StructureSet> sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        SpreadPlacement chapels = (SpreadPlacement) sets.get(chapel).placement();
        SpreadPlacement operas = (SpreadPlacement) sets.get(opera).placement();
        Structure lair = lairStructure(level, "stained_glass_moth");
        HolderSet<Biome> usual = lair.biomes();
        int chapelSpacing = chapels.spacing();
        int operaSpacing = operas.spacing();
        ChunkGenerator land = landGenerator(level);
        ChunkPos spot = lairOrigin(helper);
        helper.assertTrue(generateLair(helper, "stained_glass_moth", land, spot).isValid(), "the chapel should generate with no limit");
        try {
            BWConfig.Lair own = new BWConfig.Lair(1.5f, Optional.of(0), Optional.of(List.of(
                    new ExtraCodecs.TagOrElementLocation(Biomes.DESERT.location(), false), new ExtraCodecs.TagOrElementLocation(BiomeTags.IS_NETHER.location(), true))));
            BWConfig.use(new BWConfig(was.bossStrength(), was.healthPerExtraPlayer(), was.bosses(), was.tameAtHealth(), was.repairMinutes(), was.lairResetSeconds(), 2.0f, was.maxOfEachLair(), Map.of(chapel, own),
                    was.wildMothDimensions(), was.wildMothNights(), was.surfaceLairMapPrice(), was.undergroundLairMapPrice(), was.tamedBossesTravel(), was.wanderDistance()));
            ConfiguredLair.configure(level.registryAccess());
            helper.assertTrue(chapels.spacing() == chapelSpacing * 3, "chapel spacing should be " + chapelSpacing * 3 + ", got " + chapels.spacing());
            helper.assertTrue(operas.spacing() == operaSpacing * 2, "opera house spacing should be " + operaSpacing * 2 + ", got " + operas.spacing());
            Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            helper.assertTrue(lair.biomes().contains(biomes.getHolderOrThrow(Biomes.DESERT)) && lair.biomes().contains(biomes.getHolderOrThrow(Biomes.NETHER_WASTES)), "the chapel should use the biomes from the config");
            helper.assertFalse(lair.biomes().contains(biomes.getHolderOrThrow(Biomes.PLAINS)), "the config's biomes should replace the usual ones");
            helper.assertFalse(generateLair(helper, "stained_glass_moth", land, new ChunkPos(spot.x + 40, spot.z)).isValid(), "a limit of 0 should turn the chapel off");
        } finally {
            BWConfig.use(was);
            ConfiguredLair.configure(level.registryAccess());
        }
        helper.assertTrue(lair.biomes() == usual && chapels.spacing() == chapelSpacing, "the chapel should be back to normal");
        helper.succeed();
    }

    private static void otherModsLeaveBossesAndLairsAlone(GameTestHelper helper) {
        String shared = Services.PLATFORM.isModLoaded("forge") ? "forge" : "c";
        for (LairBoss boss : everyBoss(helper)) {
            for (String tag : List.of("bosses", "capturing_not_supported", "teleporting_not_supported")) {
                helper.assertTrue(boss.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(shared, tag))), boss.getType() + " isn't in #" + shared + ":" + tag);
            }
        }
        TagKey<Block> stays = TagKey.create(Registries.BLOCK, new ResourceLocation(shared, "relocation_not_supported"));
        for (Block block : BuiltInRegistries.BLOCK) {
            boolean ours = BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Constants.MOD_ID);
            helper.assertTrue(!ours || block.defaultBlockState().getPistonPushReaction() != PushReaction.BLOCK || block.defaultBlockState().is(stays), block + " can be carried off");
        }
        helper.succeed();
    }

    private static void everyBossHasASpawnEgg(GameTestHelper helper) {
        BlockPos floor = helper.absolutePos(HEART.below());
        Player player = helper.makeMockPlayer();
        for (LairBoss boss : everyBoss(helper)) {
            ResourceLocation id = EntityType.getKey(boss.getType()).withSuffix("_spawn_egg");
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), id + " is missing");
            String art = "/assets/" + id.getNamespace() + "/textures/item/" + id.getPath() + ".png";
            helper.assertTrue(LairGameTests.class.getResource(art) != null, art + " is missing");
            ItemStack egg = new ItemStack(BuiltInRegistries.ITEM.get(id));
            helper.assertTrue(Language.getInstance().has(egg.getDescriptionId()), id + " has no name");
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
            List<? extends Entity> hatched = present(helper, boss.getType());
            helper.assertTrue(hatched.size() == 1, id + " spawned " + hatched.size());
            hatched.forEach(Entity::discard);
        }
        helper.succeed();
    }

    private static void loaderBiomeTagsExist(GameTestHelper helper) {
        Set<ResourceLocation> tags = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getTagNames().map(TagKey::location).collect(Collectors.toSet());
        Set<String> namespaces = tags.stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet());
        Set<ResourceLocation> missing = new HashSet<>();
        int found = 0;
        for (var file : helper.getLevel().getServer().getResourceManager().listResources("tags/worldgen/biome", id -> id.getNamespace().equals(Constants.MOD_ID)).entrySet()) {
            JsonArray values;
            try (Reader reader = file.getValue().openAsReader()) {
                values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            for (JsonElement value : values) {
                if (!value.isJsonObject()) {
                    continue;
                }
                ResourceLocation tag = new ResourceLocation(value.getAsJsonObject().get("id").getAsString().replace("#", ""));
                if (namespaces.contains(tag.getNamespace())) {
                    found++;
                    if (!tags.contains(tag)) {
                        missing.add(tag);
                    }
                }
            }
        }
        helper.assertTrue(found > 0, "no lair uses a biome tag of this loader");
        helper.assertTrue(missing.isEmpty(), "these biome tags don't exist: " + missing);
        helper.succeed();
    }

    static LairHeartBlockEntity heart(GameTestHelper helper, String... bosses) {
        helper.setBlock(HEART, BWBlocks.LAIR_HEART.get());
        LairHeartBlockEntity heart = (LairHeartBlockEntity) helper.getBlockEntity(HEART);
        heart.configure(Arrays.stream(bosses).map(b -> new ResourceLocation(Constants.MOD_ID, b)).toList(), ARENA, SPAWN);
        return heart;
    }

    private static ServerPlayer enter(GameTestHelper helper) {
        ServerPlayer player = mockPlayer(helper);
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        player.moveTo(at.x, at.y, at.z, 0.0f, 0.0f);
        return player;
    }

    private static ServerPlayer mockPlayer(GameTestHelper helper) {
        return join(new MockPlayer(helper));
    }

    private static class MockPlayer extends ServerPlayer {
        MockPlayer(GameTestHelper helper) {
            super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-mock-player"));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return true;
        }
    }

    static ServerPlayer join(ServerPlayer player) {
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static List<PrimaMarionette> alivePrimas(GameTestHelper helper) {
        return present(helper, BWEntities.PRIMA_MARIONETTE.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<HarlequinMarionette> aliveHarlequins(GameTestHelper helper) {
        return present(helper, BWEntities.HARLEQUIN_MARIONETTE.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<BelfryColossus> aliveBelfryColossi(GameTestHelper helper) {
        return present(helper, BWEntities.BELFRY_COLOSSUS.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<ChandelierMedusa> aliveChandelierMedusas(GameTestHelper helper) {
        return present(helper, BWEntities.CHANDELIER_MEDUSA.get()).stream().filter(LivingEntity::isAlive).toList();
    }

    private static List<VictorianDragon> aliveVictorianDragons(GameTestHelper helper) {
        return present(helper, BWEntities.VICTORIAN_DRAGON.get()).stream().filter(LivingEntity::isAlive).toList();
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
                    helper.assertTrue(bosses.get(0).getUUID().equals(heart.state().bosses().get(0).uuid()), "heart lost the boss uuid");
                    helper.assertTrue(bosses.get(0).isPersistenceRequired(), "boss should be persistent");
                    helper.assertTrue(bosses.get(0).hasRestriction(), "boss should be tethered to the arena");
                })
                .thenExecute(() -> sweep(helper))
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
                .thenExecuteAfter(BWConfig.get().lairResetSeconds() * 20 - 60, () -> {
                    helper.assertTrue(heart.state().spawned(), "fight reset before 60 s");
                    helper.assertTrue(aliveVictorianDragons(helper).size() == 1, "boss left before 60 s");
                })
                .thenExecuteAfter(100, () -> {
                    helper.assertFalse(heart.state().spawned(), "fight should reset after 60 s");
                    helper.assertFalse(heart.state().defeated(), "a reset isn't a defeat");
                    helper.assertTrue(aliveVictorianDragons(helper).isEmpty(), "boss should despawn into the heart");
                    helper.assertTrue(heart.state().bosses().get(0).uuid() == null, "heart kept the old boss uuid");
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void killDefeatsAndOpensVault(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "victorian_dragon");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    aliveVictorianDragons(helper).get(0).kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(30, () -> {
                    leave(helper, player);
                    helper.assertTrue(aliveVictorianDragons(helper).isEmpty(), "dormant heart respawned the boss");
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void spawnsAndDefeats(GameTestHelper helper, String name) {
        LairHeartBlockEntity heart = heart(helper, name);
        placeVault(helper);
        ServerPlayer[] player = new ServerPlayer[1];
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(heart.state().spawned(), name + " heart spawned with nobody in the arena");
                    helper.assertTrue(alive(helper, name).isEmpty(), name + " showed up with nobody in the arena");
                    player[0] = enter(helper);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(heart.state().spawned(), name + " heart should be spawned");
                    List<LairBoss> bosses = alive(helper, name);
                    helper.assertTrue(bosses.size() == 1, "expected one " + name + ", got " + bosses.size());
                    LairBoss boss = bosses.get(0);
                    helper.assertTrue(boss.getUUID().equals(heart.state().bosses().get(0).uuid()), "heart lost the uuid of " + name);
                    helper.assertTrue(boss.isPersistenceRequired(), name + " should be persistent");
                    helper.assertTrue(boss.hasRestriction(), name + " should be tethered to the arena");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    boss.kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the " + name + " heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecuteAfter(80, () -> {
                    leave(helper, player[0]);
                    helper.assertTrue(alive(helper, name).isEmpty(), "dormant heart respawned " + name);
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void tameDefeats(GameTestHelper helper, String name) {
        LairHeartBlockEntity heart = heart(helper, name);
        placeVault(helper);
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockSurvivalPlayer();
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get(), 2);
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    LairBoss boss = alive(helper, name).get(0);
                    helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "full health " + name + " took the locket");
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    helper.assertTrue(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), "weakened " + name + " refused the locket");
                    helper.assertTrue(boss.getTags().contains(BindingItem.TAMED), name + " should carry the tame marker");
                    helper.assertTrue(locket.getCount() == 1, "locket should be used up");
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "tame should defeat the " + name + " heart");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                    helper.assertTrue(alive(helper, name).size() == 1, "tamed " + name + " should stay alive");
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void onlyTameableBossesTakeTheLocket(GameTestHelper helper) {
        Player tamer = helper.makeMockSurvivalPlayer();
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        for (LairBoss boss : everyBoss(helper)) {
            String name = EntityType.getKey(boss.getType()).getPath();
            boolean tameable = TAMEABLE.contains(name);
            helper.assertTrue(boss.getType().is(BWEntities.TAMEABLE_BOSSES) == tameable, name + (tameable ? " can't be tamed any more" : " can be tamed now"));
            if (!tameable) {
                boss.setHealth(boss.getMaxHealth() * 0.2f);
                helper.assertFalse(locket.interactLivingEntity(tamer, boss, InteractionHand.MAIN_HAND).consumesAction(), name + " took the locket");
                helper.assertFalse(boss.getTags().contains(BindingItem.TAMED), name + " got the tame marker");
            }
        }
        helper.assertTrue(locket.getCount() == 1, "locket shouldn't be used up");
        helper.succeed();
    }

    private static void everyLootTableGivesSomething(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        FileToIdConverter files = FileToIdConverter.json(LootDataType.TABLE.directory());
        Set<ResourceLocation> tables = new HashSet<>();
        for (ResourceLocation file : files.listMatchingResources(level.getServer().getResourceManager()).keySet()) {
            if (file.getNamespace().equals(Constants.MOD_ID) && !file.getPath().contains("/lair_map/")) {
                tables.add(files.fileToId(file));
            }
        }
        for (LairBoss boss : everyBoss(helper)) {
            helper.assertTrue(tables.contains(boss.getLootTable()), "no loot table for " + boss.getLootTable());
        }
        for (ResourceLocation id : tables) {
            LootTable table = level.getServer().getLootData().getLootTable(id);
            for (int i = 0; i < 20; i++) {
                helper.assertFalse(table.getRandomItems(params).isEmpty(), id + " came up empty");
            }
        }
        helper.succeed();
    }

    private static void flyingBossesTakeVanillaPaths(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(4, 2, 4, Blocks.STONE);
        helper.setBlock(4, 3, 4, Blocks.OAK_FENCE);
        helper.setBlock(5, 2, 4, Blocks.MAGMA_BLOCK);
        BlockPos from = helper.absolutePos(new BlockPos(0, 3, 0));
        int flyers = 0;
        for (LairBoss boss : everyBoss(helper)) {
            if (!(boss.getNavigation() instanceof FlyingPathNavigation)) {
                continue;
            }
            flyers++;
            String name = boss.getType().toString();
            helper.assertTrue(boss.getNavigation() instanceof BossFlight, name + " flies on vanilla's slow pathfinding");
            boss.moveTo(Vec3.atBottomCenterOf(from));
            for (BlockPos to : List.of(from.offset(8, 0, 8), from.offset(12, 5, -6), from.offset(-9, 8, 3))) {
                Path vanilla = new FlyingPathNavigation(boss, level).createPath(to, 1);
                Path ours = new BossFlight(boss, level).createPath(to, 1);
                helper.assertTrue(vanilla != null && ours != null && ours.sameAs(vanilla), name + " takes another path to " + to.subtract(from).toShortString());
            }
        }
        helper.assertTrue(flyers > 0, "no boss flies");
        helper.succeed();
    }

    private static void lairMapsAreSoldAndInChests(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<ResourceLocation, LairMap> chests = Map.of(BuiltInLootTables.VILLAGE_CARTOGRAPHER, LairMap.SURFACE, BuiltInLootTables.SIMPLE_DUNGEON, LairMap.UNDERGROUND);
        chests.forEach((chest, map) -> {
            LootTable table = level.getServer().getLootData().getLootTable(chest);
            String json = LootDataType.TABLE.parser().toJson(table);
            helper.assertTrue(json.contains("beastwright:lair_map/" + map.getSerializedName()), chest + " has no lair maps: " + json);
        });
        for (LairCase lair : LAIRS) {
            ResourceLocation id = new ResourceLocation(Constants.MOD_ID, "lair/" + lair.structure());
            helper.assertTrue(BWMaps.MARKS.contains(id), id + " has no mark for its map");
        }
        for (LairMap map : LairMap.values()) {
            List<VillagerTrades.ItemListing> trades = List.of(VillagerTrades.TRADES.get(VillagerProfession.CARTOGRAPHER).get(map.tradeLevel()));
            helper.assertTrue(trades.contains(map.trade()), "cartographers don't sell " + map + " maps");
            helper.assertTrue(map.draw(level, helper.absolutePos(BlockPos.ZERO)).isEmpty(), "drew a map in a world with no lairs");
        }
        helper.succeed();
    }

    private static void sealedVaultStaysShut(GameTestHelper helper) {
        placeVault(helper);
        helper.setBlock(VAULT.below(), Blocks.HOPPER);
        BlockPos pos = helper.absolutePos(VAULT);
        RewardVaultBlockEntity vault = (RewardVaultBlockEntity) helper.getBlockEntity(VAULT);
        HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(VAULT.below());
        vault.setItem(0, new ItemStack(Items.DIAMOND));
        Player miner = helper.makeMockSurvivalPlayer();
        miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(hopper.isEmpty(), "a hopper emptied the sealed vault");
                    helper.assertTrue(helper.getBlockState(VAULT).getDestroyProgress(miner, helper.getLevel(), pos) == 0.0f, "the sealed vault can be mined");
                    helper.assertFalse(opens(helper), "the sealed vault opened");
                    helper.setBlock(VAULT, helper.getBlockState(VAULT).setValue(RewardVaultBlock.SEALED, false));
                    helper.assertTrue(helper.getBlockState(VAULT).getDestroyProgress(miner, helper.getLevel(), pos) > 0.0f, "the open vault can't be mined");
                    helper.assertTrue(opens(helper), "the unsealed vault didn't open");
                })
                .thenExecuteAfter(20, () -> helper.assertFalse(hopper.isEmpty(), "a hopper can't empty the open vault"))
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static boolean opens(GameTestHelper helper) {
        ServerPlayer player = enter(helper);
        BlockPos pos = helper.absolutePos(VAULT);
        helper.getBlockState(VAULT).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        boolean open = player.containerMenu != player.inventoryMenu;
        leave(helper, player);
        return open;
    }

    private static void wildMothComesToLightsAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long time = level.getDayTime();
        BlockPos spot = helper.absolutePos(HEART).above(40);
        BlockPos lamp = spot.below(3);
        level.setDayTime(6000);
        helper.startSequence()
                .thenExecuteAfter(5, () -> level.setBlockAndUpdate(lamp, Blocks.GLOWSTONE.defaultBlockState()))
                .thenWaitUntil(() -> assertLight(helper, spot, 12))
                .thenExecute(() -> {
                    helper.assertTrue(MothNightSpawner.spawnAt(level, spot) == null, "a wild moth spawned at noon");
                    level.setDayTime(18000);
                    level.removeBlock(lamp, false);
                })
                .thenWaitUntil(() -> assertLight(helper, spot, 0))
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(MothNightSpawner.spawnAt(level, spot) == null, "a wild moth spawned with no light around");
                    level.setBlockAndUpdate(lamp, Blocks.GLOWSTONE.defaultBlockState());
                })
                .thenWaitUntil(() -> assertLight(helper, spot, 12))
                .thenExecute(() -> {
                    StainedGlassMoth moth = MothNightSpawner.spawnAt(level, spot);
                    level.removeBlock(lamp, false);
                    level.setDayTime(time);
                    helper.assertTrue(moth != null, "no wild moth next to a light at midnight, sky " + level.getBrightness(LightLayer.SKY, spot) + " minus " + level.getSkyDarken());
                    moth.discard();
                    helper.assertTrue(moth.isNightSpawn(), "a wild moth thinks it's the chapel's boss");
                    helper.assertTrue(!moth.getLootTable().equals(BWEntities.STAINED_GLASS_MOTH.get().create(level).getLootTable()), "a wild moth drops the boss's loot");
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void assertLight(GameTestHelper helper, BlockPos pos, int expected) {
        int light = helper.getLevel().getBrightness(LightLayer.BLOCK, pos);
        helper.assertTrue(light == expected, "block light is " + light + ", should be " + expected);
    }

    private static void everyLairIsRegistered(GameTestHelper helper) {
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (LairCase lair : LAIRS) {
            Structure structure = lairStructure(helper.getLevel(), lair.structure());
            helper.assertTrue(structure instanceof LairStructure || structure instanceof SurfaceLairStructure, lair.structure() + " isn't registered as a lair");
            helper.assertTrue(structure.biomes().contains(biomes.getHolderOrThrow(lair.biome())), lair.structure() + " should allow " + lair.biome().location());
            ResourceKey<Biome> wrong = lair.seabed() ? Biomes.PLAINS : Biomes.DEEP_DARK;
            helper.assertFalse(structure.biomes().contains(biomes.getHolderOrThrow(wrong)), lair.structure() + " should exclude " + wrong.location());
        }
        helper.succeed();
    }

    private static void operaNeedsBothMarionettes(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "prima_marionette", "harlequin_marionette");
        placeVault(helper);
        ServerPlayer player = enter(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(alivePrimas(helper).size() == 1, "prima should spawn");
                    helper.assertTrue(aliveHarlequins(helper).size() == 1, "harlequin should spawn with prima");
                    alivePrimas(helper).get(0).kill();
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(heart.state().defeated(), "opera defeated with harlequin still up");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, true);
                    aliveHarlequins(helper).get(0).kill();
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    helper.assertTrue(heart.state().defeated(), "opera should be defeated once both are down");
                    helper.assertBlockProperty(VAULT, RewardVaultBlock.SEALED, false);
                })
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void untameableIgnoresBinding(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "belfry_colossus");
        ServerPlayer player = enter(helper);
        Player tamer = helper.makeMockSurvivalPlayer();
        ItemStack locket = new ItemStack(BWItems.BINDING_LOCKET.get());
        tamer.setItemInHand(InteractionHand.MAIN_HAND, locket);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    BelfryColossus boss = aliveBelfryColossi(helper).get(0);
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
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void rotatedLairTurnsTheArena(GameTestHelper helper) {
        BlockPos heartPos = new BlockPos(6, 1, 6);
        BlockPos vault = new BlockPos(3, 2, 2);
        ServerPlayer player = mockPlayer(helper);
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 2.0, 2.5));
        player.moveTo(at.x, at.y, at.z, 0.0f, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockPresent(BWBlocks.LAIR_HEART.get(), heartPos);
                    LairHeartBlockEntity heart = (LairHeartBlockEntity) helper.getBlockEntity(heartPos);
                    helper.assertTrue(heart.state().spawned(), "heart didn't see a player in the turned arena");
                    VictorianDragon boss = aliveVictorianDragons(helper).get(0);
                    Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 2, 3)));
                    helper.assertTrue(boss.position().distanceTo(home) < 2.0, "boss spawned at " + boss.position() + ", not the turned spawn " + home);
                    helper.assertBlockProperty(vault, RewardVaultBlock.SEALED, true);
                    boss.kill();
                })
                .thenExecuteAfter(5, () -> {
                    leave(helper, player);
                    LairHeartBlockEntity heart = (LairHeartBlockEntity) helper.getBlockEntity(heartPos);
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the heart");
                    helper.assertBlockProperty(vault, RewardVaultBlock.SEALED, false);
                })
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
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
                .get(ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(Constants.MOD_ID, "lair/" + lair)));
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
        List<StructurePiece> templates = start.getPieces().stream().filter(p -> !(p instanceof LairCavernPiece)).toList();
        BoundingBox main = templates.get(0).getBoundingBox();
        List<StructurePiece> pieces = templates.stream().filter(p -> p == templates.get(0) || !main.isInside(p.getBoundingBox().getCenter())).toList();
        helper.assertTrue(pieces.size() == lair.pieces(), lair.structure() + " should have " + lair.pieces() + " template pieces, got " + pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            for (int j = i + 1; j < pieces.size(); j++) {
                helper.assertFalse(pieces.get(i).getBoundingBox().intersects(pieces.get(j).getBoundingBox()), lair.structure() + " pieces " + i + " and " + j + " overlap");
            }
        }
        BoundingBox template = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        Vec3i size = level.getServer().getStructureManager().get(new ResourceLocation(Constants.MOD_ID, "lair/" + lair.template())).orElseThrow().getSize();
        helper.assertTrue(template.getYSpan() == size.getY()
                        && Math.min(template.getXSpan(), template.getZSpan()) == Math.min(size.getX(), size.getZ())
                        && Math.max(template.getXSpan(), template.getZSpan()) == Math.max(size.getX(), size.getZ()),
                lair.structure() + " pieces span " + template.getXSpan() + "x" + template.getYSpan() + "x" + template.getZSpan() + ", template is " + size.toShortString());
        List<StructurePiece> caverns = start.getPieces().stream().filter(p -> p instanceof LairCavernPiece).toList();
        if (lairStructure(level, lair.structure()) instanceof LairStructure) {
            helper.assertTrue(caverns.size() == 1, lair.structure() + " should have one cavern piece, got " + caverns.size());
            int floor = ((LairCavernPiece) caverns.get(0)).floorY();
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
        StructureTemplate template = level.getServer().getStructureManager().get(new ResourceLocation(Constants.MOD_ID, "lair/glass_chapel")).orElseThrow();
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
        return (PoolElementStructurePiece) start.getPieces().get(0);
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
        List<StructureTemplate.StructureBlockInfo> air = level.getServer().getStructureManager().get(new ResourceLocation(Constants.MOD_ID, "lair/" + template)).orElseThrow()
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
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static ResourceLocation templateOf(ServerLevel level, PoolElementStructurePiece part) {
        CompoundTag element = (CompoundTag) StructurePoolElement.CODEC
                .encodeStart(RegistryOps.create(NbtOps.INSTANCE, level.registryAccess()), part.getElement()).result().orElseThrow();
        return new ResourceLocation(element.getString("location"));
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
            SpreadPlacement placement = (SpreadPlacement) sets.get(new ResourceLocation(Constants.MOD_ID, "lair/" + lair)).placement();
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
        List<ChunkAccess> chunks = ChunkPos.rangeClosed(new ChunkPos(origin), 8).<ChunkAccess>map(c -> level.getChunk(c.x, c.z)).toList();
        return placeGeode(new WorldGenRegion(level, chunks, ChunkStatus.FEATURES, 1), origin);
    }

    private static void lighthouseBastionHasRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().get(new ResourceLocation(Constants.MOD_ID, "lair/lighthouse_rock")).orElseThrow();
        BlockPos at = helper.absolutePos(BlockPos.ZERO).offset(-1600, 0, 1600);
        StructurePlaceSettings settings = new StructurePlaceSettings();
        template.placeInWorld(level, at, at, settings, level.random, Block.UPDATE_CLIENTS);
        BlockPos pos = template.filterBlocks(at, settings, BWBlocks.LAIR_HEART.get()).get(0).pos();
        LairHeartBlockEntity heart = (LairHeartBlockEntity) level.getBlockEntity(pos);
        Vec3 spawn = Vec3.atBottomCenterOf(pos.offset(heart.state().spawn(Rotation.NONE)));
        AABB core = BWEntities.LIGHTHOUSE_BASTION.get().getDimensions().makeBoundingBox(spawn);
        helper.assertTrue(level.noCollision(core), "no room for the bastion at " + spawn.subtract(Vec3.atLowerCornerOf(at)));
        level.removeBlock(pos, false);
        helper.succeed();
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }

    private static void defeatedFloodedLairStillBuffs(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "chandelier_medusa");
        pool(helper, 4);
        ServerPlayer player = swim(helper);
        helper.startSequence()
                .thenExecuteAfter(5, () -> aliveChandelierMedusas(helper).get(0).kill())
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(heart.state().defeated(), "kill should defeat the medusa heart");
                    player.removeAllEffects();
                })
                .thenExecuteAfter(LairHeartBlockEntity.BUFF_INTERVAL + 5, () -> {
                    leave(helper, player);
                    assertSwimBuffs(helper, player, true);
                })
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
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
                .thenExecute(() -> sweep(helper))
                .thenSucceed();
    }
}
