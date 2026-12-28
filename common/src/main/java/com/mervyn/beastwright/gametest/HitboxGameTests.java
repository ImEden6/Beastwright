package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.CathedralColossus;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.ColossusMarionette;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mervyn.beastwright.entity.KintsugiKilnShard;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mervyn.beastwright.entity.LairBoss;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import com.mervyn.beastwright.entity.PrimaMarionette;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.entity.VictorianDragon;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;

import static com.mervyn.beastwright.gametest.LairGameTests.heart;
import static com.mervyn.beastwright.gametest.LairGameTests.leave;
import static com.mervyn.beastwright.gametest.TameGameTests.bind;
import static com.mervyn.beastwright.gametest.TameGameTests.fold;
import static com.mervyn.beastwright.gametest.TameGameTests.husk;
import static com.mervyn.beastwright.gametest.TameGameTests.move;
import static com.mervyn.beastwright.gametest.TameGameTests.platform;
import static com.mervyn.beastwright.gametest.TameGameTests.survivor;
import static com.mervyn.beastwright.gametest.TameGameTests.test;

public class HitboxGameTests {

    private static final BlockPos BOSS = new BlockPos(4, 2, 4);
    private static final int ACTION_BLEND = 2;

    private record Parted(String name, Supplier<? extends EntityType<? extends LairBoss>> type) {
    }

    private static final List<Parted> PARTED = List.of(
            new Parted("victorian_dragon", BWEntities.VICTORIAN_DRAGON),
            new Parted("belfry_colossus", BWEntities.BELFRY_COLOSSUS),
            new Parted("orrery_leviathan", BWEntities.ORRERY_LEVIATHAN),
            new Parted("colossus_marionette", BWEntities.COLOSSUS_MARIONETTE),
            new Parted("prima_marionette", BWEntities.PRIMA_MARIONETTE),
            new Parted("harlequin_marionette", BWEntities.HARLEQUIN_MARIONETTE),
            new Parted("cathedral_colossus", BWEntities.CATHEDRAL_COLOSSUS),
            new Parted("kintsugi_serpent", BWEntities.KINTSUGI_SERPENT),
            new Parted("chandelier_medusa", BWEntities.CHANDELIER_MEDUSA),
            new Parted("cupola_orbweaver", BWEntities.CUPOLA_ORBWEAVER),
            new Parted("conservatory_stag", BWEntities.CONSERVATORY_STAG),
            new Parted("lighthouse_bastion", BWEntities.LIGHTHOUSE_BASTION),
            new Parted("pneumatic_wyvern", BWEntities.PNEUMATIC_WYVERN),
            new Parted("bathysphere_angler", BWEntities.BATHYSPHERE_ANGLER)
    );

    static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        for (Parted boss : PARTED) {
            tests.add(test("hitbox_" + boss.name() + "_parts", 140, helper -> partsFollow(helper, boss)));
        }
        tests.add(test("hitbox_serpent_has_no_parts_burrowed", 40, HitboxGameTests::burrowed));
        tests.add(test("serpent_surfaces_clear_of_walls", 40, HitboxGameTests::surfacesClearOfWalls));
        tests.add(test("boss_bar_only_shows_in_a_fight", 200, HitboxGameTests::barOnlyInAFight));
        tests.add(test("serpent_gets_a_full_second_bar", 40, HitboxGameTests::secondBar));
        tests.add(test("hitbox_melee_on_a_part", 100, HitboxGameTests::melee));
        tests.add(test("hitbox_arrow_hits_medusa_bell", 60, helper -> arrow(helper, BWEntities.CHANDELIER_MEDUSA.get(), "bell")));
        tests.add(test("hitbox_arrow_hits_angler_hull", 60, helper -> arrow(helper, BWEntities.BATHYSPHERE_ANGLER.get(), "hull_front_left")));
        tests.add(test("hitbox_arrow_hits_lighthouse_lantern", 60, helper -> arrow(helper, BWEntities.LIGHTHOUSE_BASTION.get(), "lantern")));
        tests.add(test("hitbox_bastion_core_is_hollow", 100, HitboxGameTests::hollow));
        tests.add(test("hitbox_bastion_can_be_walked_under", 100, HitboxGameTests::underTheBelly));
        tests.add(test("hitbox_bastion_can_be_stood_on", 100, HitboxGameTests::onTop));
        tests.add(test("hitbox_bastion_blows_stop_at_a_ceiling", 40, HitboxGameTests::sealedAbove));
        tests.add(test("hitbox_bastion_can_be_built_under_once_settled", 60, HitboxGameTests::builtUnder));
        tests.add(test("hitbox_explosion_counts_once_on_angler", 40, helper -> explosion(helper, BWEntities.BATHYSPHERE_ANGLER.get(), new Vec3(5.5, 7.5, 0.0))));
        tests.add(test("hitbox_explosion_counts_once_on_dragon", 40, helper -> explosion(helper, BWEntities.VICTORIAN_DRAGON.get(), new Vec3(2.5, 6.5, 4.0))));
        tests.add(test("hitbox_lockets_ingots_and_hand_through_a_part", 80, HitboxGameTests::interactions));
        tests.add(test("hitbox_own_attacks_ignore_parts", 60, HitboxGameTests::ownAttacks));
        tests.add(test("hitbox_parts_are_not_bosses_or_saved", 60, HitboxGameTests::notBossesOrSaved));
        tests.add(test("aim_dragon_turns_to_bite", 600, HitboxGameTests::dragonAims));
        tests.add(test("aim_medusa_turns_to_whip", 800, HitboxGameTests::medusaAims));
        tests.add(test("aim_stag_charges_straight", 2700, HitboxGameTests::stagCharges));
        tests.add(test("aim_dragon_bite_can_be_sidestepped", 800, HitboxGameTests::dragonSidestep));
        tests.add(test("floors_stop_a_requiem", 600, HitboxGameTests::floors));
        tests.add(test("lands_medusa_whip_after_swoop", 800, HitboxGameTests::medusaWhip));
        tests.add(test("lands_harlequin_toss", 1200, HitboxGameTests::harlequinToss));
        tests.add(test("marionettes_dont_fight_each_other", 1200, HitboxGameTests::marionettesTogether));
        tests.add(test("lands_colossus_cleave", 1500, helper -> colossus(helper, ColossusMarionette.ATK_CLEAVE, 0)));
        tests.add(test("lands_colossus_uppercut", 1500, helper -> colossus(helper, ColossusMarionette.ATK_GROUND_DRIVE, 22)));
        tests.add(test("lands_dragon_tail_whip_from_the_front", 800, helper -> dragonLands(helper, VictorianDragon.ATK_TAIL_WHIP, 5.0, 7.0)));
        tests.add(test("lands_dragon_roar", 800, helper -> dragonLands(helper, VictorianDragon.ATK_ROAR, 8.0, 9.0)));
        tests.add(test("lands_belfry_barrage_at_twelve_blocks", 800, HitboxGameTests::belfryBarrage));
        tests.add(test("lands_leviathan_ring_on_the_ground", 800, HitboxGameTests::leviathanRing));
        tests.add(test("lands_serpent_shards_at_five_blocks", 200, HitboxGameTests::serpentShards));
        tests.add(test("lands_cathedral_finale_at_ten_blocks", 1200, HitboxGameTests::cathedralFinale));
        tests.add(test("misses_dragon_tail_whip_in_front", 800, HitboxGameTests::tailMissesFront));
        tests.add(test("misses_dragon_roar_at_twelve_blocks", 800, HitboxGameTests::roarMisses));
        tests.add(test("medusa_dies_on_the_ground", 100, helper -> diesOnTheGround(helper, BWEntities.CHANDELIER_MEDUSA.get(), 5.4, 34)));
        tests.add(test("leviathan_dies_on_the_ground", 100, helper -> diesOnTheGround(helper, BWEntities.ORRERY_LEVIATHAN.get(), 6.2, 39)));
        tests.add(test("moth_dies_on_the_ground", 100, helper -> diesOnTheGround(helper, BWEntities.STAINED_GLASS_MOTH.get(), 4.3, 40)));
        tests.add(test("angler_dies_on_the_ground", 100, helper -> diesOnTheGround(helper, BWEntities.BATHYSPHERE_ANGLER.get(), 4.1, 45)));
        tests.add(test("misses_lighthouse_sweep_behind", 1200, HitboxGameTests::sweepMissesBehind));
        tests.add(test("lands_lighthouse_stomp_at_twelve_blocks", 800, HitboxGameTests::stompReach));
        tests.add(test("lands_lighthouse_bite_at_seven_blocks", 800, HitboxGameTests::biteReach));
        tests.add(test("aim_lighthouse_turns_slowly", 200, HitboxGameTests::turnsSlowly));
        tests.add(test("lighthouse_walks_at_its_clips_pace", 200, HitboxGameTests::walkPace));
        tests.add(pose("angler_bite", BWEntities.BATHYSPHERE_ANGLER.get(), BathysphereAngler::triggerAttack, BathysphereAngler.ATK_SNAP_LUNGE, 5.0, 22));
        tests.add(pose("belfry_spire_slam", BWEntities.BELFRY_COLOSSUS.get(), BelfryColossus::triggerAttack, BelfryColossus.ATK_SPIRE_SLAM, 5.0, 21));
        tests.add(pose("cathedral_nave_stomp", BWEntities.CATHEDRAL_COLOSSUS.get(), CathedralColossus::triggerAttack, CathedralColossus.ATK_NAVE_STOMP, 5.0, 25));
        tests.add(pose("medusa_prism_cage", BWEntities.CHANDELIER_MEDUSA.get(), ChandelierMedusa::triggerAttack, ChandelierMedusa.ATK_PRISM_CAGE, 4.0, 29));
        tests.add(pose("colossus_overhead_crush", BWEntities.COLOSSUS_MARIONETTE.get(), ColossusMarionette::triggerAttack, ColossusMarionette.ATK_OVERHEAD_CRUSH, 4.0, 30));
        tests.add(pose("stag_antler_cleave", BWEntities.CONSERVATORY_STAG.get(), ConservatoryStag::triggerAttack, ConservatoryStag.ATK_ANTLER_CLEAVE, 4.0, 17));
        tests.add(pose("orbweaver_cage_drop", BWEntities.CUPOLA_ORBWEAVER.get(), CupolaOrbweaver::triggerAttack, CupolaOrbweaver.ATK_PAVILION_CAGE_DROP, 5.0, 33));
        tests.add(pose("harlequin_pounce", BWEntities.HARLEQUIN_MARIONETTE.get(), HarlequinMarionette::triggerAttack, HarlequinMarionette.ATK_VAULT_POUNCE, 3.0, 34));
        tests.add(pose("serpent_coil_crush", BWEntities.KINTSUGI_SERPENT.get(), KintsugiSerpent::triggerAttack, KintsugiSerpent.ATK_COIL_CRUSH, 5.0, 15));
        tests.add(pose("lighthouse_stomp", BWEntities.LIGHTHOUSE_BASTION.get(), LighthouseBastion::triggerAttack, LighthouseBastion.ATK_QUAKE_STOMP, 10.0, 36));
        tests.add(pose("leviathan_tail_lash", BWEntities.ORRERY_LEVIATHAN.get(), OrreryLeviathan::triggerAttack, OrreryLeviathan.ATK_COMET_TAIL_LASH, 6.0, 17));
        tests.add(pose("wyvern_piledriver", BWEntities.PNEUMATIC_WYVERN.get(), PneumaticWyvern::triggerAttack, PneumaticWyvern.ATK_TAIL_PILEDRIVER, 6.0, 18));
        tests.add(pose("prima_rapier", BWEntities.PRIMA_MARIONETTE.get(), PrimaMarionette::triggerAttack, PrimaMarionette.ATK_RAPIER_LUNGE, 3.0, 17));
        tests.add(pose("moth_gale_clap", BWEntities.STAINED_GLASS_MOTH.get(), StainedGlassMoth::triggerAttack, StainedGlassMoth.ATK_GALE_CLAP, 4.0, 20));
        tests.add(pose("dragon_bite", BWEntities.VICTORIAN_DRAGON.get(), VictorianDragon::triggerAttack, VictorianDragon.ATK_BITE, 6.0, 14));
        return PickedTests.of(tests);
    }

    private static void barOnlyInAFight(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<LairBoss> bosses = LairGameTests.everyBoss(helper);
        for (LairBoss boss : bosses) {
            boss.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(BOSS)));
            helper.assertTrue(!barShows(boss), name(boss) + " shows its bar before the fight");
            boss.setTarget(player);
            helper.assertTrue(barShows(boss), name(boss) + " has no bar in a fight");
            boss.setTarget(null);
        }
        helper.startSequence()
                .thenExecuteAfter(80, () -> bosses.forEach(boss -> helper.assertTrue(barShows(boss), name(boss) + " drops its bar the moment it loses its target")))
                .thenExecuteAfter(30, () -> {
                    for (LairBoss boss : bosses) {
                        helper.assertTrue(!boss.fighting(), name(boss) + " is still fighting for players it can't see");
                        helper.assertTrue(!barShows(boss), name(boss) + " keeps its bar after the fight");
                        boss.setTarget(player);
                        helper.assertTrue(barShows(boss), name(boss) + " has no bar in its second fight");
                        if (boss instanceof LairKeeper) {
                            boss.addTag(BindingItem.TAMED);
                            helper.assertTrue(!barShows(boss), "a tamed " + name(boss) + " shows a bar");
                        } else if (boss instanceof StainedGlassMoth moth) {
                            moth.setNightSpawn(true);
                            helper.assertTrue(!barShows(boss), "a wild moth shows a bar");
                        }
                    }
                })
                .thenSucceed();
    }

    private static String name(LairBoss boss) {
        return EntityType.getKey(boss.getType()).getPath();
    }

    private static void secondBar(GameTestHelper helper) {
        KintsugiSerpent serpent = BWEntities.KINTSUGI_SERPENT.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        helper.assertTrue(serpent.barArt().getPath().equals("kintsugi_serpent"), "first bar is " + serpent.barArt());
        for (float[] step : new float[][]{{1.0f, 1.0f}, {0.75f, 0.5f}, {0.5f, 0.0f}}) {
            serpent.setHealth(serpent.getMaxHealth() * step[0]);
            helper.assertTrue(Math.abs(bar(serpent, 1).getProgress() - step[1]) < 0.01f, "first bar at " + step[0] + " health shows " + bar(serpent, 0).getProgress());
        }
        serpent.setStage(KintsugiSerpent.STAGE_2);
        helper.assertTrue(serpent.barArt().getPath().equals("kintsugi_serpent_stage2"), "second bar is " + serpent.barArt());
        for (float[] step : new float[][]{{0.5f, 1.0f}, {0.25f, 0.5f}}) {
            serpent.setHealth(serpent.getMaxHealth() * step[0]);
            helper.assertTrue(Math.abs(bar(serpent, 1).getProgress() - step[1]) < 0.01f, "second bar at " + step[0] + " health shows " + bar(serpent, 0).getProgress());
        }
        helper.assertTrue(serpent.barId().equals(Optional.of(bar(serpent, 0).getId())), "the client can't tell whose bar it is");
        serpent.setHealth(0.0f);
        serpent.tick();
        helper.assertTrue(bar(serpent, 0).getProgress() == 0.0f, "a dead serpent still shows " + bar(serpent, 0).getProgress());
        helper.succeed();
    }

    private static boolean barShows(LairBoss boss) {
        return bar(boss, 2).isVisible();
    }

    private static ServerBossEvent bar(LairBoss boss, int ticks) {
        try {
            Method think = Mob.class.getDeclaredMethod("customServerAiStep", ServerLevel.class);
            Field bar = LairBoss.class.getDeclaredField("bossBar");
            think.setAccessible(true);
            bar.setAccessible(true);
            for (int i = 0; i < ticks; i++) {
                think.invoke(boss, boss.level());
            }
            return (ServerBossEvent) bar.get(boss);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static List<BossPart> parts(GameTestHelper helper, LairBoss boss) {
        return new ArrayList<>(helper.getLevel().getEntities(BWEntities.BOSS_PART.get(), new AABB(helper.absolutePos(BOSS)).inflate(48.0), p -> p.boss() == boss && !p.isRemoved()));
    }

    private static List<?> shapes(LairBoss boss) {
        try {
            Method method = LairBoss.class.getDeclaredMethod("parts");
            method.setAccessible(true);
            return (List<?>) method.invoke(boss);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean complete(GameTestHelper helper, LairBoss boss) {
        List<?> shapes = shapes(boss);
        List<BossPart> parts = parts(helper, boss);
        return !shapes.isEmpty() && parts.size() == shapes.size() && parts.stream().map(BossPart::shape).toList().containsAll(shapes);
    }

    static BossPart part(GameTestHelper helper, LairBoss boss, String name) {
        return parts(helper, boss).stream().filter(p -> p.shape().name().equals(name)).findFirst().orElseThrow();
    }

    private static void face(LairBoss boss, float yaw) {
        boss.setYRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
    }

    private static void placed(GameTestHelper helper, LairBoss boss, float yaw) {
        helper.assertTrue(Math.abs(boss.yBodyRot - yaw) < 0.1f, "body yaw is " + boss.yBodyRot);
        for (BossPart part : parts(helper, boss)) {
            BossPart.Shape shape = part.shape();
            Vec3 offset = part.position().subtract(boss.position());
            Vec3 expected = yaw == 0.0f ? new Vec3(shape.x(), shape.y(), shape.z()) : new Vec3(-shape.z(), shape.y(), shape.x());
            helper.assertTrue(offset.distanceTo(expected) < 0.01, shape.name() + " at yaw " + yaw + " is at " + offset + ", expected " + expected);
            helper.assertTrue(Math.abs(part.getBoundingBox().getXsize() - shape.width()) < 0.01 && Math.abs(part.getBoundingBox().getYsize() - shape.height()) < 0.01, shape.name() + " box is " + part.getBoundingBox());
        }
    }

    private static void gone(GameTestHelper helper, LairBoss boss, String how) {
        int left = parts(helper, boss).size();
        helper.assertTrue(left == 0, left + " parts left after " + how);
    }

    private static void partsFollow(GameTestHelper helper, Parted entry) {
        LairBoss boss = helper.spawnWithNoFreeWill(entry.type().get(), BOSS);
        boss.setNoGravity(true);
        LairBoss[] dying = new LairBoss[1];
        LairBoss[] folded = new LairBoss[1];
        ServerPlayer[] owner = new ServerPlayer[1];
        face(boss, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(complete(helper, boss), "expected " + shapes(boss) + ", got " + parts(helper, boss).size() + " parts");
                    placed(helper, boss, 0.0f);
                    face(boss, 90.0f);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(complete(helper, boss), "parts changed, got " + parts(helper, boss).size());
                    placed(helper, boss, 90.0f);
                    boss.discard();
                    gone(helper, boss, "discard");
                    dying[0] = helper.spawnWithNoFreeWill(entry.type().get(), BOSS);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(complete(helper, dying[0]), "no parts on the second boss");
                    dying[0].hurt(dying[0].damageSources().genericKill(), 1000000.0f);
                    helper.assertTrue(!dying[0].isAlive(), "boss didn't die");
                })
                .thenExecuteAfter(3, () -> {
                    gone(helper, dying[0], "death");
                    dying[0].discard();
                    if (boss instanceof LairKeeper) {
                        owner[0] = survivor(helper, 1.5, 2.0, 1.5);
                        folded[0] = helper.spawnWithNoFreeWill(entry.type().get(), BOSS);
                        bind(helper, (LairKeeper) folded[0], owner[0]);
                    }
                })
                .thenExecuteAfter(3, () -> {
                    if (folded[0] != null) {
                        helper.assertTrue(complete(helper, folded[0]), "no parts on the tamed boss");
                        fold(helper, (LairKeeper) folded[0], owner[0]);
                        gone(helper, folded[0], "folding");
                        leave(helper, owner[0]);
                    }
                })
                .thenSucceed();
    }

    private static void burrowed(GameTestHelper helper) {
        KintsugiSerpent serpent = helper.spawnWithNoFreeWill(BWEntities.KINTSUGI_SERPENT.get(), BOSS);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(complete(helper, serpent), "parts missing");
                    serpent.triggerAttack(KintsugiSerpent.ATK_BURROW_EMERGE);
                })
                .thenExecuteAfter(3, () -> {
                    gone(helper, serpent, "burrowing");
                    serpent.triggerAttack(KintsugiSerpent.ATK_NONE);
                })
                .thenExecuteAfter(3, () -> helper.assertTrue(complete(helper, serpent), "parts didn't come back"))
                .thenSucceed();
    }

    private static void surfacesClearOfWalls(GameTestHelper helper) {
        platform(helper, -5, 14, 110, -5, 14, Blocks.STONE);
        for (int y = 111; y <= 117; y++) {
            platform(helper, 7, 7, y, -5, 14, Blocks.STONE);
        }
        ServerPlayer player = survivor(helper, 4.5, 111.0, 4.5);
        KintsugiSerpent serpent = helper.spawnWithNoFreeWill(BWEntities.KINTSUGI_SERPENT.get(), new BlockPos(0, 111, 4));
        Vec3 last = serpent.position();
        int moved = 0;
        for (int i = 0; i < 100; i++) {
            serpent.surfaceNear(player);
            helper.assertTrue(helper.getLevel().noCollision(serpent), "serpent came up inside a wall at " + helper.relativeVec(serpent.position()));
            helper.assertTrue(helper.relativeVec(serpent.position()).x < 7.0, "serpent came up behind the wall");
            moved += serpent.position().equals(last) ? 0 : 1;
            last = serpent.position();
        }
        helper.assertTrue(moved > 90, "serpent only moved " + moved + " times");
        serpent.discard();
        leave(helper, player);
        helper.succeed();
    }

    private static float swing(GameTestHelper helper, ServerPlayer player, LairBoss boss, net.minecraft.world.entity.Entity at, boolean critical) {
        for (int i = 0; i < 30; i++) {
            player.doTick();
        }
        move(helper, player, 4.5, 2.0, 1.5);
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.setOnGround(!critical);
        player.fallDistance = critical ? 1.0f : 0.0f;
        boss.setHealth(boss.getMaxHealth());
        boss.invulnerableTime = 0;
        player.attack(at);
        return boss.getMaxHealth() - boss.getHealth();
    }

    private static void melee(GameTestHelper helper) {
        platform(helper, 2, 6, 1, 0, 3, Blocks.STONE);
        ServerPlayer player = survivor(helper, 4.5, 2.0, 1.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        LairBoss boss = helper.spawnWithNoFreeWill(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    BossPart head = part(helper, boss, "head");
                    float direct = swing(helper, player, boss, boss, false);
                    float through = swing(helper, player, boss, head, false);
                    float directCrit = swing(helper, player, boss, boss, true);
                    float throughCrit = swing(helper, player, boss, head, true);
                    helper.assertTrue(through > 0.0f && Math.abs(through - direct) < 0.01f, "part hit did " + through + ", direct " + direct);
                    helper.assertTrue(throughCrit > through * 1.2f && Math.abs(throughCrit - directCrit) < 0.01f, "crit through part " + throughCrit + ", direct " + directCrit + ", plain " + through);
                    leave(helper, player);
                })
                .thenSucceed();
    }

    private static void arrow(GameTestHelper helper, EntityType<? extends LairBoss> type, String name) {
        LairBoss boss = helper.spawnWithNoFreeWill(type, BOSS);
        boss.setNoGravity(true);
        face(boss, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    Vec3 aim = part(helper, boss, name).getBoundingBox().getCenter();
                    Vec3 from = aim.add(6.0, 0.0, 0.0);
                    helper.assertTrue(boss.getBoundingBox().inflate(0.5).clip(from, aim.add(-6.0, 0.0, 0.0)).isEmpty(), "the shot would reach the old box anyway");
                    Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
                    arrow.setNoGravity(true);
                    arrow.shoot(-1.0, 0.0, 0.0, 2.0f, 0.0f);
                    helper.getLevel().addFreshEntity(arrow);
                })
                .thenWaitUntil(() -> helper.assertTrue(boss.getHealth() < boss.getMaxHealth(), "arrow went through the " + name))
                .thenSucceed();
    }

    private static void explosion(GameTestHelper helper, EntityType<? extends LairBoss> type, Vec3 offset) {
        LairBoss boss = helper.spawnWithNoFreeWill(type, BOSS);
        boss.setNoGravity(true);
        face(boss, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    ServerLevel level = helper.getLevel();
                    Vec3 at = boss.position().add(offset);
                    Explosion blast = new ServerExplosion(level, null, null, null, at, 4.0f, false, Explosion.BlockInteraction.KEEP);
                    ExplosionDamageCalculator calculator = new ExplosionDamageCalculator();
                    float most = calculator.getEntityDamageAmount(blast, boss, ServerExplosion.getSeenPercent(at, boss));
                    float sum = most;
                    int touched = 0;
                    for (BossPart part : parts(helper, boss)) {
                        if (part.position().distanceTo(at) < 8.0) {
                            float amount = calculator.getEntityDamageAmount(blast, part, ServerExplosion.getSeenPercent(at, part));
                            most = Math.max(most, amount);
                            sum += amount;
                            touched++;
                        }
                    }
                    helper.assertTrue(touched >= 2 && sum > most * 1.8f, "blast only reaches " + touched + " parts, " + sum + " over " + most);
                    boss.hurt(level.damageSources().explosion(null, null), most);
                    float once = boss.getMaxHealth() - boss.getHealth();
                    boss.setHealth(boss.getMaxHealth());
                    boss.invulnerableTime = 0;
                    level.explode(null, at.x, at.y, at.z, 4.0f, Level.ExplosionInteraction.NONE);
                    float taken = boss.getMaxHealth() - boss.getHealth();
                    helper.assertTrue(taken > once * 0.5f && taken < once * 1.05f, "blast took " + taken + ", a single hit takes " + once);
                })
                .thenSucceed();
    }

    private static void hollow(GameTestHelper helper) {
        platform(helper, 2, 6, 1, 0, 3, Blocks.STONE);
        ServerPlayer player = survivor(helper, 4.5, 2.0, 1.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertFalse(boss.isPickable() || boss.canBeCollidedWith(null) || boss.isPushable(), "the entity box can be clicked, stood on or pushed");
                    for (BossPart part : parts(helper, boss)) {
                        helper.assertTrue(part.isPickable(), part.shape().name() + " can't be clicked");
                        helper.assertFalse(part.canBeCollidedWith(null), part.shape().name() + " is solid on a wild boss");
                        helper.assertTrue(swing(helper, player, boss, part, false) > 0.0f, "hitting the " + part.shape().name() + " did nothing");
                    }
                    boss.tame(player);
                    boss.setStaying(true);
                    helper.assertFalse(boss.isPickable() || boss.canBeCollidedWith(null), "the entity box is solid once settled");
                    for (BossPart part : parts(helper, boss)) {
                        helper.assertTrue(part.isPickable() && part.canBeCollidedWith(null), part.shape().name() + " isn't solid once settled");
                    }
                    boss.discard();
                    leave(helper, player);
                })
                .thenSucceed();
    }

    private static void underTheBelly(GameTestHelper helper) {
        platform(helper, 2, 7, 1, -4, 16, Blocks.STONE);
        ServerPlayer player = survivor(helper, 4.5, 2.0, -3.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, BOSS);
        move(helper, pig, 5.0, 2.0, 5.0);
        face(boss, 0.0f);
        Vec3 start = pig.position();
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(pig.position().subtract(start).horizontalDistance() < 0.01, "pushed " + pig.position().subtract(start) + " under a wild boss");
                    walkThrough(helper, player, "wild");
                    boss.tame(player);
                    boss.setStaying(true);
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(pig.position().subtract(start).horizontalDistance() < 0.01, "pushed " + pig.position().subtract(start) + " under a settled boss");
                    walkThrough(helper, player, "settled");
                    move(helper, player, 4.5, 2.0, 6.5);
                    player.move(MoverType.SELF, new Vec3(0.0, 1.5, 0.0));
                    double rose = player.getY() - boss.getY();
                    helper.assertTrue(rose < 0.8, "head went " + rose + " up into a settled hull");
                    boss.discard();
                    leave(helper, player);
                    platform(helper, 2, 7, 1, -4, 16, Blocks.AIR);
                })
                .thenSucceed();
    }

    private static void walkThrough(GameTestHelper helper, ServerPlayer player, String state) {
        move(helper, player, 4.5, 2.0, -3.5);
        double from = player.getZ();
        player.move(MoverType.SELF, new Vec3(0.0, 0.0, 16.0));
        helper.assertTrue(player.getZ() - from > 15.9, "stopped after " + (player.getZ() - from) + " blocks under a " + state + " boss");
    }

    private static void onTop(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, BOSS);
        pig.setNoGravity(true);
        face(boss, 0.0f);
        boss.tame(owner);
        boss.setStaying(true);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    for (Vec3 top : List.of(new Vec3(0.0, 5.98, 2.2), new Vec3(0.0, 4.69, 5.9), new Vec3(4.3, 5.0, 4.8), new Vec3(-4.3, 5.0, -4.8))) {
                        Vec3 above = boss.position().add(top).add(0.0, 0.5, 0.0);
                        pig.snapTo(above.x, above.y, above.z);
                        pig.move(MoverType.SELF, new Vec3(0.0, -1.0, 0.0));
                        double height = pig.getY() - boss.getY();
                        helper.assertTrue(Math.abs(height - top.y) < 0.01, "stood at " + height + " over " + top);
                    }
                    boss.discard();
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void sealedAbove(GameTestHelper helper) {
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Husk husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, BOSS);
        husk.setNoGravity(true);
        room(helper, Blocks.STONE);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    move(helper, husk, 12.5, 10.0, 4.5);
                    helper.assertFalse(boss.strikes(husk), "struck through the walls of a room 8 blocks up");
                    room(helper, Blocks.AIR);
                    helper.assertTrue(boss.strikes(husk), "missed a husk 8 blocks up in the open");
                    Vec3 head = boss.position().add(0.0, 4.5, 5.9);
                    husk.snapTo(head.x, head.y, head.z);
                    helper.assertTrue(boss.strikes(husk), "missed a husk on its head");
                    boss.discard();
                    husk.discard();
                })
                .thenSucceed();
    }

    private static void room(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(11, 9, 3, 14, 13, 6)) {
            if (pos.getX() == 11 || pos.getX() == 14 || pos.getY() == 9 || pos.getY() == 13 || pos.getZ() == 3 || pos.getZ() == 6) {
                helper.setBlock(pos, block);
            }
        }
    }

    private static void builtUnder(GameTestHelper helper) {
        platform(helper, 2, 6, 1, 2, 6, Blocks.STONE);
        ServerPlayer owner = survivor(helper, 0.5, 2.0, 0.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        BlockPos floor = new BlockPos(3, 1, 3);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    place(helper, owner, floor);
                    helper.assertBlockPresent(Blocks.AIR, floor.above());
                    boss.tame(owner);
                    boss.setStaying(true);
                })
                .thenExecuteAfter(3, () -> {
                    place(helper, owner, floor);
                    helper.assertBlockPresent(Blocks.STONE, floor.above());
                    boss.discard();
                    leave(helper, owner);
                    platform(helper, 2, 6, 1, 2, 6, Blocks.AIR);
                    helper.setBlock(floor.above(), Blocks.AIR);
                })
                .thenSucceed();
    }

    private static void place(GameTestHelper helper, ServerPlayer player, BlockPos floor) {
        ItemStack stone = new ItemStack(Items.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        BlockPos at = helper.absolutePos(floor);
        player.gameMode.useItemOn(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false));
    }

    private static void interactions(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper, 1.5, 2.0, 1.5);
        LairKeeper boss = helper.spawnWithNoFreeWill(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        LairKeeper[] back = new LairKeeper[1];
        ItemStack[] locket = new ItemStack[1];
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    boss.setHealth(boss.getMaxHealth() * 0.2f);
                    owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BWItems.BINDING_LOCKET.get()));
                    helper.assertTrue(owner.interactOn(part(helper, boss, "lantern"), InteractionHand.MAIN_HAND, part(helper, boss, "lantern").position()).consumesAction(), "part refused the locket");
                    locket[0] = owner.getMainHandItem();
                    helper.assertTrue(locket[0].is(BWItems.BOUND_LOCKET.get()), "expected a bound locket, got " + locket[0]);
                    helper.assertTrue(owner.getUUID().equals(boss.getOwnerUUID()), "boss not tamed");

                    boss.setHealth(boss.getMaxHealth() - 40.0f);
                    owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 3));
                    owner.interactOn(part(helper, boss, "lantern"), InteractionHand.MAIN_HAND, part(helper, boss, "lantern").position());
                    helper.assertTrue(boss.getHealth() == boss.getMaxHealth() - 15.0f, "ingot healed to " + boss.getHealth());
                    helper.assertTrue(owner.getMainHandItem().getCount() == 2, "ingots left " + owner.getMainHandItem().getCount());

                    owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    owner.interactOn(part(helper, boss, "lantern"), InteractionHand.MAIN_HAND, part(helper, boss, "lantern").position());
                    helper.assertTrue(boss.staying(), "empty hand on a part didn't make it stay");
                    owner.interactOn(part(helper, boss, "head"), InteractionHand.MAIN_HAND, part(helper, boss, "head").position());
                    helper.assertFalse(boss.staying(), "second click didn't make it follow");

                    owner.setItemInHand(InteractionHand.MAIN_HAND, locket[0]);
                    owner.setShiftKeyDown(true);
                    owner.interactOn(part(helper, boss, "lantern"), InteractionHand.MAIN_HAND, part(helper, boss, "lantern").position());
                    owner.setShiftKeyDown(false);
                    helper.assertTrue(boss.isRemoved(), "part didn't fold the boss");
                    helper.assertTrue(owner.getMainHandItem().is(BWItems.BOUND_LOCKET.get()), "folding ate the locket, hand " + owner.getMainHandItem());
                    gone(helper, boss, "folding");
                    leave(helper, owner);
                })
                .thenSucceed();
    }

    private static void ownAttacks(GameTestHelper helper) {
        LairBoss boss = helper.spawnWithNoFreeWill(BWEntities.KINTSUGI_SERPENT.get(), BOSS);
        KintsugiKilnShard[] shard = new KintsugiKilnShard[1];
        double[] end = new double[1];
        face(boss, 0.0f);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    BossPart head = part(helper, boss, "head");
                    helper.assertFalse(head.hurtServer(helper.getLevel(), boss.damageSources().mobAttack(boss), 10.0f), "boss hurt itself through a part");
                    Vec3 at = head.getBoundingBox().getCenter();
                    helper.getLevel().explode(boss, at.x, at.y, at.z, 3.0f, Level.ExplosionInteraction.NONE);
                    shard[0] = BWEntities.KINTSUGI_KILN_SHARD.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
                    shard[0].snapTo(at.x + 4.0, at.y, at.z);
                    shard[0].configure(boss, new Vec3(-0.95, 0.0, 0.0));
                    helper.getLevel().addFreshEntity(shard[0]);
                    end[0] = at.x - 2.0;
                })
                .thenWaitUntil(() -> helper.assertTrue(shard[0].getX() < end[0], "shard stopped at " + (shard[0].getX() - end[0]) + " past the head"))
                .thenExecute(() -> helper.assertTrue(boss.getHealth() == boss.getMaxHealth(), "boss hurt itself, health " + boss.getHealth()))
                .thenSucceed();
    }

    private static void notBossesOrSaved(GameTestHelper helper) {
        LairHeartBlockEntity heart = heart(helper, "chandelier_medusa");
        ServerPlayer player = survivor(helper, 1.5, 2.0, 1.5);
        player.setInvulnerable(true);
        helper.startSequence()
                .thenExecuteAfter(40, () -> {
                    List<ChandelierMedusa> bosses = helper.getLevel().getEntitiesOfClass(ChandelierMedusa.class, new AABB(helper.absolutePos(BOSS)).inflate(48.0));
                    helper.assertTrue(bosses.size() == 1, "heart spawned " + bosses.size());
                    helper.assertTrue(heart.state().bosses().size() == 1 && heart.state().bosses().getFirst().uuid().equals(bosses.getFirst().getUUID()), "heart tracks " + heart.state().bosses());
                    List<BossPart> parts = parts(helper, bosses.getFirst());
                    helper.assertTrue(complete(helper, bosses.getFirst()), "parts missing, got " + parts.size());
                    for (BossPart part : parts) {
                        helper.assertFalse(part.saveAsPassenger(TagValueOutput.createWithContext(ProblemReporter.DISCARDING, part.registryAccess())), "part would be saved");
                    }
                    bosses.getFirst().discard();
                    leave(helper, player);
                })
                .thenSucceed();
    }

    private static Husk dummy(GameTestHelper helper, double x, double y, double z) {
        Husk husk = husk(helper, BOSS);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        husk.setHealth(1000.0f);
        move(helper, husk, x, y, z);
        return husk;
    }

    private static boolean struck(LivingEntity entity) {
        boolean struck = entity.getHealth() < entity.getMaxHealth();
        entity.setHealth(entity.getMaxHealth());
        entity.invulnerableTime = 0;
        entity.clearFire();
        return struck;
    }

    private static void hold(LivingEntity entity, Vec3 at) {
        entity.snapTo(at.x, at.y, at.z, 0.0f, 0.0f);
        entity.setDeltaMovement(Vec3.ZERO);
    }

    private static final class Drill {
        private final LairBoss boss;
        private final int attack;
        private final IntConsumer trigger;
        private final IntPredicate swap;
        private int last;
        private boolean forcing;
        int ticks;
        int longest;

        private Drill(LairBoss boss, int attack, IntConsumer trigger, IntPredicate swap) {
            this.boss = boss;
            this.attack = attack;
            this.trigger = trigger;
            this.swap = swap;
        }

        boolean step() {
            int now = boss.activeAttack();
            if (now == 0) {
                forcing = false;
                ticks = 0;
            } else if (last == 0) {
                forcing = swap.test(now);
            }
            if (forcing && now != 0 && now != attack) {
                trigger.accept(attack);
                now = attack;
            }
            last = now;
            if (now != attack) {
                ticks = 0;
                return false;
            }
            longest = Math.max(longest, ++ticks);
            return true;
        }
    }

    private static void arena(GameTestHelper helper, boolean stone) {
        platform(helper, -10, 40, 1, -14, 22, stone ? Blocks.STONE : Blocks.AIR);
    }

    private static void hits(GameTestHelper helper, Drill drill, LivingEntity target, int from) {
        boolean[] landed = new boolean[1];
        helper.onEachTick(() -> {
            boolean attacking = drill.step();
            if (struck(target) && attacking && drill.ticks >= from) {
                landed[0] = true;
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(landed[0], "attack never landed, ran " + drill.longest + " ticks, boss at " + target.position().subtract(drill.boss.position())))
                .thenExecute(() -> arena(helper, false))
                .thenSucceed();
    }

    private static void turnsAndHits(GameTestHelper helper, Drill drill, Husk husk) {
        boolean[] landed = new boolean[1];
        helper.onEachTick(() -> {
            boolean attacking = drill.step();
            if (attacking && drill.ticks == 1) {
                Vec3 to = husk.position().subtract(drill.boss.position());
                face(drill.boss, (float) Math.toDegrees(Math.atan2(-to.x, to.z)) - 90.0f);
            }
            if (struck(husk) && attacking) {
                landed[0] = true;
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(landed[0], "never hit the target beside it, ran " + drill.longest + " ticks"))
                .thenExecute(() -> arena(helper, false))
                .thenSucceed();
    }

    private static <T extends LairBoss> TestFunction pose(String name, EntityType<T> type, ObjIntConsumer<T> trigger, int attack, double reach, int clip) {
        return test("pose_" + name, 400, helper -> {
            arena(helper, true);
            T boss = helper.spawn(type, BOSS);
            face(boss, -90.0f);
            Husk husk = dummy(helper, 4.5 + reach, 2.0, 4.5);
            boss.setTarget(husk);
            Drill drill = new Drill(boss, attack, a -> trigger.accept(boss, a), a -> true);
            Vec3 home = boss.position();
            Vec3 spot = husk.position();
            int[] first = new int[1];
            helper.onEachTick(() -> {
                boolean attacking = drill.step();
                if (struck(husk) && attacking && first[0] == 0) {
                    first[0] = drill.ticks;
                }
                boss.setPos(home);
                boss.setDeltaMovement(Vec3.ZERO);
                hold(husk, spot);
            });
            helper.startSequence()
                    .thenWaitUntil(() -> helper.assertTrue(first[0] != 0, "never hit, ran " + drill.longest + " ticks"))
                    .thenExecute(() -> {
                        helper.assertTrue(first[0] == clip + ACTION_BLEND, "hit " + first[0] + " ticks after it was picked, the clip says " + clip);
                        boss.discard();
                        husk.discard();
                        arena(helper, false);
                    })
                    .thenSucceed();
        });
    }

    private static void dragonAims(GameTestHelper helper) {
        arena(helper, true);
        VictorianDragon dragon = helper.spawn(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        Husk husk = dummy(helper, 9.5, 2.0, 4.5);
        dragon.setTarget(husk);
        turnsAndHits(helper, new Drill(dragon, VictorianDragon.ATK_BITE, dragon::triggerAttack, a -> dragon.distanceTo(husk) <= 9.0), husk);
    }

    private static void dragonSidestep(GameTestHelper helper) {
        arena(helper, true);
        VictorianDragon dragon = helper.spawn(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        face(dragon, -90.0f);
        Husk husk = dummy(helper, 10.0, 2.0, 4.5);
        dragon.setTarget(husk);
        Drill drill = new Drill(dragon, VictorianDragon.ATK_BITE, dragon::triggerAttack, a -> dragon.distanceTo(husk) <= 9.0);
        int[] bites = new int[1];
        boolean[] hit = new boolean[2];
        Vec3[] spot = new Vec3[1];
        helper.onEachTick(() -> {
            boolean biting = drill.step();
            if (biting && drill.ticks == 1) {
                bites[0]++;
            }
            if (struck(husk) && biting && bites[0] <= 2) {
                hit[bites[0] - 1] = true;
            }
            if (!biting) {
                spot[0] = dragon.position().add(5.5, 0.0, 0.0);
            } else if (bites[0] == 2 && drill.ticks == 12) {
                spot[0] = spot[0].add(0.0, 0.0, 7.0);
            }
            hold(husk, spot[0]);
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bites[0] == 2 && drill.ticks >= 20, "waiting for two bites, got " + bites[0]))
                .thenExecute(() -> {
                    helper.assertTrue(hit[0], "bite missed a target that stood still");
                    helper.assertFalse(hit[1], "bite followed a target that stepped aside");
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void medusaAims(GameTestHelper helper) {
        arena(helper, true);
        ChandelierMedusa medusa = helper.spawn(BWEntities.CHANDELIER_MEDUSA.get(), BOSS);
        move(helper, medusa, 4.5, 6.5, 4.5);
        Husk husk = dummy(helper, 11.5, 2.0, 4.5);
        medusa.setTarget(husk);
        turnsAndHits(helper, new Drill(medusa, ChandelierMedusa.ATK_WHIP_LASH, medusa::triggerAttack, a -> medusa.distanceTo(husk) <= 10.0), husk);
    }

    private static void medusaWhip(GameTestHelper helper) {
        arena(helper, true);
        ChandelierMedusa medusa = helper.spawn(BWEntities.CHANDELIER_MEDUSA.get(), BOSS);
        move(helper, medusa, 4.5, 6.5, 4.5);
        Husk husk = dummy(helper, 12.5, 2.0, 4.5);
        medusa.setTarget(husk);
        hits(helper, new Drill(medusa, ChandelierMedusa.ATK_WHIP_LASH, medusa::triggerAttack, a -> medusa.distanceTo(husk) <= 10.0), husk, 0);
    }

    private static void harlequinToss(GameTestHelper helper) {
        arena(helper, true);
        HarlequinMarionette boss = helper.spawn(BWEntities.HARLEQUIN_MARIONETTE.get(), BOSS);
        Husk husk = dummy(helper, 11.5, 2.0, 4.5);
        boss.setTarget(husk);
        hits(helper, new Drill(boss, HarlequinMarionette.ATK_SHEAR_TOSS, boss::triggerAttack,
                a -> a == HarlequinMarionette.ATK_FLURRY_SNIP), husk, 0);
    }

    private static void marionettesTogether(GameTestHelper helper) {
        arena(helper, true);
        PrimaMarionette prima = helper.spawn(BWEntities.PRIMA_MARIONETTE.get(), BOSS);
        HarlequinMarionette harlequin = helper.spawn(BWEntities.HARLEQUIN_MARIONETTE.get(), BOSS);
        move(helper, harlequin, 4.5, 2.0, 7.5);
        Husk husk = dummy(helper, 7.0, 2.0, 6.0);
        prima.setTarget(husk);
        harlequin.setTarget(husk);
        int[] blows = new int[2];
        helper.onEachTick(() -> {
            helper.assertTrue(prima.getLastHurtByMob() != harlequin && harlequin.getLastHurtByMob() != prima, "they hit each other");
            if (husk.getLastHurtByMob() != null && struck(husk)) {
                blows[husk.getLastHurtByMob() == prima ? 0 : 1]++;
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(blows[0] >= 4 && blows[1] >= 4, "only landed " + blows[0] + " and " + blows[1]))
                .thenExecute(() -> {
                    prima.discard();
                    harlequin.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void diesOnTheGround(GameTestHelper helper, EntityType<? extends LairBoss> type, double hover, int lands) {
        arena(helper, true);
        LairBoss boss = helper.spawn(type, BOSS);
        boss.setNoAi(true);
        move(helper, boss, 4.5, 2.0 + hover, 4.5);
        boss.kill(helper.getLevel());
        helper.runAfterDelay(lands, () -> {
            double left = boss.getY() - helper.absolutePos(BOSS).getY();
            helper.assertTrue(Math.abs(left) < 0.05, "still " + left + " up");
            boss.discard();
            arena(helper, false);
            helper.succeed();
        });
    }

    private static void colossus(GameTestHelper helper, int attack, int from) {
        arena(helper, true);
        ColossusMarionette boss = helper.spawn(BWEntities.COLOSSUS_MARIONETTE.get(), BOSS);
        Husk husk = dummy(helper, 11.5, 2.0, 4.5);
        boss.setTarget(husk);
        hits(helper, new Drill(boss, attack, boss::triggerAttack, a -> boss.distanceTo(husk) <= 4.2), husk, from);
    }

    private static void dragonLands(GameTestHelper helper, int attack, double distance, double picked) {
        arena(helper, true);
        VictorianDragon dragon = helper.spawn(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        face(dragon, -90.0f);
        Husk husk = dummy(helper, 4.5 + distance, 2.0, 4.5);
        dragon.setTarget(husk);
        hits(helper, new Drill(dragon, attack, dragon::triggerAttack, a -> dragon.distanceTo(husk) <= picked), husk, 0);
    }

    private static void belfryBarrage(GameTestHelper helper) {
        arena(helper, true);
        BelfryColossus boss = helper.spawn(BWEntities.BELFRY_COLOSSUS.get(), BOSS);
        Husk husk = dummy(helper, 16.5, 2.0, 4.5);
        Vec3[] spot = {husk.position()};
        boss.setTarget(husk);
        helper.onEachTick(() -> {
            if (boss.activeAttack() == BelfryColossus.ATK_NONE) {
                spot[0] = boss.position().add(12.0, 0.0, 0.0);
            }
            hold(husk, spot[0]);
        });
        hits(helper, new Drill(boss, BelfryColossus.ATK_BEAM_BARRAGE, boss::triggerAttack, a -> boss.distanceTo(husk) > 9.0), husk, 0);
    }

    private static void leviathanRing(GameTestHelper helper) {
        arena(helper, true);
        OrreryLeviathan leviathan = helper.spawn(BWEntities.ORRERY_LEVIATHAN.get(), BOSS);
        Husk husk = dummy(helper, 12.5, 2.0, 4.5);
        leviathan.setTarget(husk);
        Drill drill = new Drill(leviathan, OrreryLeviathan.ATK_WING_NOVA_PULSE, leviathan::triggerAttack, a -> leviathan.distanceTo(husk) <= 13.0);
        helper.onEachTick(() -> {
            drill.step();
            struck(husk);
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(husk.hasEffect(MobEffects.GLOWING), "ring never reached the ground, ran " + drill.longest + " ticks"))
                .thenExecute(() -> arena(helper, false))
                .thenSucceed();
    }

    private static void serpentShards(GameTestHelper helper) {
        arena(helper, true);
        KintsugiSerpent serpent = helper.spawn(BWEntities.KINTSUGI_SERPENT.get(), BOSS);
        Husk husk = dummy(helper, 9.5, 2.0, 4.5);
        int[] ticks = new int[1];
        boolean[] landed = new boolean[1];
        serpent.setHealth(serpent.getMaxHealth() * 0.45f);
        helper.onEachTick(() -> {
            hold(husk, serpent.position().add(5.0, 0.0, 0.0));
            if (serpent.activeAttack() == KintsugiSerpent.ATK_PHASE_TRANSITION) {
                ticks[0]++;
            }
            if (struck(husk) && ticks[0] > 22) {
                landed[0] = true;
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(landed[0], "no shard hit after the blast, transition ran " + ticks[0] + " ticks"))
                .thenExecute(() -> arena(helper, false))
                .thenSucceed();
    }

    private static void cathedralFinale(GameTestHelper helper) {
        arena(helper, true);
        CathedralColossus boss = helper.spawn(BWEntities.CATHEDRAL_COLOSSUS.get(), BOSS);
        Husk husk = dummy(helper, 14.5, 2.0, 4.5);
        boss.setTarget(husk);
        Drill drill = new Drill(boss, CathedralColossus.ATK_ORGAN_REQUIEM, boss::triggerAttack,
                a -> a == CathedralColossus.ATK_ROSE_BEAM || a == CathedralColossus.ATK_SANCTUARY);
        helper.onEachTick(() -> hold(husk, boss.position().add(10.0, 0.0, 0.0)));
        hits(helper, drill, husk, 45);
    }

    private static void floors(GameTestHelper helper) {
        platform(helper, -8, 20, 9, -8, 16, Blocks.STONE);
        CathedralColossus boss = helper.spawn(BWEntities.CATHEDRAL_COLOSSUS.get(), new BlockPos(4, 10, 4));
        int ceiling = 11 + (int) Math.ceil(boss.getBbHeight());
        platform(helper, -8, 20, ceiling, -8, 16, Blocks.STONE);
        ServerPlayer level = survivor(helper, 14.5, 10.0, 4.5);
        ServerPlayer below = survivor(helper, 9.5, 4.0, 4.5);
        ServerPlayer above = survivor(helper, 9.5, ceiling + 1.0, 4.5);
        for (ServerPlayer player : List.of(level, below, above)) {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            player.setHealth(200.0f);
        }
        Drill drill = new Drill(boss, CathedralColossus.ATK_ORGAN_REQUIEM, boss::triggerAttack, a -> true);
        Vec3 stand = boss.position();
        helper.getLevel().getEntitiesOfClass(LairBoss.class, boss.getBoundingBox().inflate(64.0), e -> e != boss).forEach(LairBoss::discard);
        boolean[] armed = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(70, () -> {
                    boss.setTarget(level);
                    armed[0] = true;
                })
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 56, "requiem ran " + drill.longest + " ticks"))
                .thenExecute(() -> {
                    helper.assertTrue(level.getHealth() < level.getMaxHealth(), "player on the same floor wasn't hit");
                    helper.assertTrue(below.getHealth() == below.getMaxHealth(), "slam went through the floor below");
                    helper.assertTrue(above.getHealth() == above.getMaxHealth(), "slam went through the floor above");
                    leave(helper, level);
                    leave(helper, below);
                    leave(helper, above);
                    platform(helper, -8, 20, 9, -8, 16, Blocks.AIR);
                    platform(helper, -8, 20, ceiling, -8, 16, Blocks.AIR);
                })
                .thenSucceed();
        helper.onEachTick(() -> {
            hold(boss, stand);
            hold(level, stand.add(10.0, 0.0, 0.0));
            if (armed[0]) {
                drill.step();
            }
        });
    }

    private static void stagCharges(GameTestHelper helper) {
        arena(helper, true);
        ConservatoryStag stag = helper.spawn(BWEntities.CONSERVATORY_STAG.get(), BOSS);
        Husk husk = dummy(helper, 18.5, 2.0, 4.5);
        stag.setTarget(husk);
        Drill drill = new Drill(stag, ConservatoryStag.ATK_ANTLER_CHARGE, a -> {
        }, a -> false);
        Vec3 home = stag.position();
        List<Vec3> path = new ArrayList<>();
        helper.onEachTick(() -> {
            boolean charging = drill.step();
            struck(husk);
            if (!charging) {
                if (path.size() < 23) {
                    path.clear();
                    hold(stag, home);
                    hold(husk, home.add(14.0, 0.0, 0.0));
                }
                return;
            }
            if (drill.ticks >= 8 && drill.ticks <= 30 && path.size() < 23) {
                path.add(stag.position());
            }
            if (drill.ticks == 10) {
                hold(husk, stag.position().add(4.0, 0.0, 10.0));
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(path.size() >= 23, "no full charge yet, " + path.size()))
                .thenExecute(() -> {
                    Vec3 start = path.getFirst();
                    Vec3 dir = path.get(2).subtract(start).multiply(1.0, 0.0, 1.0).normalize();
                    helper.assertTrue(path.getLast().subtract(start).horizontalDistance() > 8.0, "charge only covered " + path.getLast().subtract(start));
                    for (Vec3 at : path) {
                        Vec3 off = at.subtract(start).multiply(1.0, 0.0, 1.0);
                        double sideways = off.subtract(dir.scale(off.dot(dir))).length();
                        helper.assertTrue(sideways < 0.5, "charge bent " + sideways + " blocks");
                    }
                    stag.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void tailMissesFront(GameTestHelper helper) {
        arena(helper, true);
        VictorianDragon dragon = helper.spawn(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        Husk husk = dummy(helper, 9.5, 2.0, 4.5);
        Husk front = dummy(helper, 4.5, 2.0, 12.5);
        dragon.setTarget(husk);
        Drill drill = new Drill(dragon, VictorianDragon.ATK_TAIL_WHIP, dragon::triggerAttack, a -> dragon.distanceTo(husk) <= 7.0);
        boolean[] hit = new boolean[1];
        helper.onEachTick(() -> {
            boolean attacking = drill.step();
            struck(husk);
            if (struck(front) && attacking) {
                hit[0] = true;
            }
            Vec3 look = dragon.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
            hold(front, dragon.position().add(look.scale(5.0)));
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 22, "no tail whip yet"))
                .thenExecute(() -> {
                    helper.assertFalse(hit[0], "tail whip hit in front");
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void roarMisses(GameTestHelper helper) {
        arena(helper, true);
        VictorianDragon dragon = helper.spawn(BWEntities.VICTORIAN_DRAGON.get(), BOSS);
        Husk husk = dummy(helper, 16.0, 2.0, 4.5);
        dragon.setTarget(husk);
        Drill drill = new Drill(dragon, VictorianDragon.ATK_ROAR, dragon::triggerAttack, a -> true);
        boolean[] hit = new boolean[1];
        helper.onEachTick(() -> {
            boolean attacking = drill.step();
            if (struck(husk) && attacking) {
                hit[0] = true;
            }
            hold(husk, dragon.position().add(11.5, 0.0, 0.0));
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 34, "no full roar yet, " + drill.longest))
                .thenExecute(() -> {
                    helper.assertFalse(hit[0], "roar hit at 11.5 blocks");
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void stompReach(GameTestHelper helper) {
        arena(helper, true);
        LighthouseBastion bastion = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Husk near = dummy(helper, 16.5, 2.0, 4.5);
        Husk far = dummy(helper, -10.5, 2.0, 4.5);
        bastion.setTarget(near);
        Drill drill = new Drill(bastion, LighthouseBastion.ATK_QUAKE_STOMP, bastion::triggerAttack, a -> true);
        boolean[] hit = new boolean[2];
        helper.onEachTick(() -> {
            boolean stomping = drill.step();
            hit[0] |= struck(near) && stomping;
            hit[1] |= struck(far) && stomping;
            hold(near, bastion.position().add(12.0, 0.0, 0.0));
            hold(far, bastion.position().add(-15.0, 0.0, 0.0));
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 45, "no full stomp yet, " + drill.longest))
                .thenExecute(() -> {
                    helper.assertTrue(hit[0], "stomp missed at 12 blocks");
                    helper.assertFalse(hit[1], "stomp hit at 15 blocks");
                    bastion.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void biteReach(GameTestHelper helper) {
        arena(helper, true);
        LighthouseBastion bastion = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Husk husk = dummy(helper, 4.5, 2.0, 11.5);
        bastion.setTarget(husk);
        Drill drill = new Drill(bastion, LighthouseBastion.ATK_SNAP_LUNGE, bastion::triggerAttack, a -> true);
        boolean[] hit = new boolean[1];
        double floor = husk.getY();
        helper.onEachTick(() -> {
            boolean lunging = drill.step();
            if (struck(husk) && lunging) {
                hit[0] = true;
            }
            Vec3 ahead = bastion.position().add(Vec3.directionFromRotation(0.0f, bastion.getYHeadRot()).scale(7.0));
            hold(husk, new Vec3(ahead.x, floor, ahead.z));
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 40, "no full lunge yet, " + drill.longest))
                .thenExecute(() -> {
                    helper.assertTrue(hit[0], "bite missed 7 blocks ahead");
                    bastion.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void turnsSlowly(GameTestHelper helper) {
        arena(helper, true);
        LighthouseBastion bastion = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        face(bastion, 0.0f);
        Husk husk = dummy(helper, 4.5, 2.0, -7.5);
        bastion.setTarget(husk);
        float[] last = new float[3];
        float[] most = new float[1];
        float[] turned = new float[1];
        helper.onEachTick(() -> {
            float[] now = {bastion.getYRot(), bastion.yBodyRot, bastion.getYHeadRot()};
            for (int i = 0; i < now.length; i++) {
                most[0] = Math.max(most[0], Math.abs(Mth.wrapDegrees(now[i] - last[i])));
            }
            turned[0] += Math.abs(Mth.wrapDegrees(now[1] - last[1]));
            System.arraycopy(now, 0, last, 0, now.length);
        });
        helper.startSequence()
                .thenExecuteAfter(120, () -> {
                    helper.assertTrue(turned[0] > 150.0f, "only turned " + turned[0]);
                    helper.assertTrue(most[0] < 5.01f, "turned " + most[0] + " degrees in a tick");
                    bastion.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }

    private static void walkPace(GameTestHelper helper) {
        platform(helper, -2, 10, 1, -2, 48, Blocks.STONE);
        LighthouseBastion bastion = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        face(bastion, 0.0f);
        Husk husk = EntityTypes.HUSK.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        move(helper, husk, 4.5, 2.0, 46.5);
        helper.onEachTick(() -> bastion.setTarget(husk));
        double[] from = new double[1];
        helper.startSequence()
                .thenExecuteAfter(30, () -> from[0] = bastion.getZ())
                .thenExecuteAfter(60, () -> {
                    double speed = (bastion.getZ() - from[0]) / 3.0;
                    Constants.LOG.info("lighthouse bastion walks at {} blocks a second", speed);
                    helper.assertTrue(speed > 1.8 && speed < 2.0, "walks at " + speed + " blocks a second");
                    bastion.discard();
                    platform(helper, -2, 10, 1, -2, 48, Blocks.AIR);
                })
                .thenSucceed();
    }

    private static void sweepMissesBehind(GameTestHelper helper) {
        arena(helper, true);
        LighthouseBastion bastion = helper.spawn(BWEntities.LIGHTHOUSE_BASTION.get(), BOSS);
        Husk front = dummy(helper, 24.5, 2.0, 4.5);
        Husk behind = dummy(helper, -2.5, 2.0, 4.5);
        bastion.setTarget(front);
        Drill drill = new Drill(bastion, LighthouseBastion.ATK_SOLAR_SWEEP, bastion::triggerAttack, a -> true);
        boolean[] hit = new boolean[2];
        Vec3 home = bastion.position();
        helper.onEachTick(() -> {
            boolean sweeping = drill.step();
            hit[0] |= struck(front) && sweeping;
            hit[1] |= struck(behind) && sweeping;
            if (!sweeping) {
                bastion.setPos(home);
                bastion.setDeltaMovement(Vec3.ZERO);
            }
            hold(front, bastion.position().add(20.0, 0.0, 0.0));
            hold(behind, bastion.position().add(-7.0, 0.0, 0.0));
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(drill.longest >= 61, "no full sweep yet, " + drill.longest))
                .thenExecute(() -> {
                    helper.assertTrue(hit[0], "sweep missed what it was aimed at");
                    helper.assertFalse(hit[1], "sweep hit behind");
                    bastion.discard();
                    arena(helper, false);
                })
                .thenSucceed();
    }
}
