package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

public class CupolaOrbweaver extends LairKeeper {

    public static final int ATK_NONE = 0;
    public static final int ATK_ARCH_SKEWER = 1;
    public static final int ATK_BALUSTRADE_SWEEP = 2;
    public static final int ATK_BALUSTRADE_SWEEP_RIGHT = 3;
    public static final int ATK_REFRACTED_MOONBEAM = 4;
    public static final int ATK_PAVILION_CAGE_DROP = 5;

    public static final int ARCH_SKEWER_TICKS = 48;
    public static final int BALUSTRADE_SWEEP_TICKS = 48;
    public static final int MOONBEAM_MAX_TICKS = 56;
    public static final int CAGE_DROP_TICKS = 52;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(CupolaOrbweaver.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(CupolaOrbweaver.class, EntityDataSerializers.INT);

    private static final ResourceLocation MOONBEAM_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "cupola_moonbeam");

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/cupola_orbweaver/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_pavilion_sway");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("tetrapod_glide");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("shattered_cupola_death");
    private static final RawAnimation ARCH_SKEWER = RawAnimation.begin().thenPlay("arch_skewer_flurry");
    private static final RawAnimation BALUSTRADE_SWEEP = RawAnimation.begin().thenPlay("balustrade_sweep");
    private static final RawAnimation BALUSTRADE_SWEEP_RIGHT = RawAnimation.begin().thenPlay("balustrade_sweep_right");
    private static final RawAnimation REFRACTED_MOONBEAM = RawAnimation.begin().thenPlay("refracted_moonbeam");
    private static final RawAnimation PAVILION_CAGE_DROP = RawAnimation.begin().thenPlay("pavilion_cage_drop");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("abdomen", 3.2f, 3.0f, 0.0, 5.4, -0.2),
            new BossPart.Shape("crown", 2.4f, 1.6f, 0.0, 8.4, -0.2),
            new BossPart.Shape("deck", 3.2f, 1.9f, 0.0, 3.5, -0.2)
    );

    private static final BossPart.Shape DOOR = new BossPart.Shape("door", 1.2f, 4.1f, 0.0, 2.3, -1.75);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;
    private CupolaMoonbeam activeBeam;

    public CupolaOrbweaver(EntityType<? extends CupolaOrbweaver> type, Level level) {
        super(type, level);
        this.xpReward = 220;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 340.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new OrbweaverAttackGoal());
        goalSelector.addGoal(2, new OrbweaverChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        registerTargets();
        registerCompanionGoals(1.0);
    }

    @Override
    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    @Override
    protected List<BossPart.Shape> parts() {
        return PARTS;
    }

    @Override
    protected BossPart.Shape door() {
        return DOOR;
    }

    // The core reaches the ground but the body starts 3.5 blocks up, so only the parts are solid
    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean partsSolid() {
        return settled();
    }

    @Override
    protected void pushEntities() {
        if (!settled()) {
            super.pushEntities();
        }
    }

    public int attackTick() {
        return entityData.get(DATA_ATTACK_TICK);
    }

    public void triggerAttack(int attack) {
        if (activeAttack() == ATK_REFRACTED_MOONBEAM && attack != ATK_REFRACTED_MOONBEAM) {
            endActiveBeam();
        }
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
    }

    private void endActiveBeam() {
        if (activeBeam != null) {
            if (activeBeam.isAlive()) {
                activeBeam.discard();
            }
            activeBeam = null;
        }
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return BOSS_LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(5.0);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        bossBar.setVisible(!tamed());

        if (activeAttack() == ATK_REFRACTED_MOONBEAM && attackTick() >= MOONBEAM_MAX_TICKS) {
            endActiveBeam();
            triggerAttack(ATK_NONE);
            attackCooldown = 26;
        }

        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            endActiveBeam();
            playSound(SoundEvents.GLASS_BREAK, 1.8f, 0.6f);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 0.7f);
        }
        if (deathTicks == 11 || deathTicks == 21) {
            playSound(SoundEvents.GLASS_BREAK, 1.8f, 0.75f);
        }
        if (deathTicks == 35) {
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0f, 0.55f);
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.4f, 0.65f);
        }
        if (deathTicks >= 68 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<CupolaOrbweaver> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<CupolaOrbweaver> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_ARCH_SKEWER -> state.setAndContinue(ARCH_SKEWER);
                case ATK_BALUSTRADE_SWEEP -> state.setAndContinue(BALUSTRADE_SWEEP);
                case ATK_BALUSTRADE_SWEEP_RIGHT -> state.setAndContinue(BALUSTRADE_SWEEP_RIGHT);
                case ATK_REFRACTED_MOONBEAM -> state.setAndContinue(REFRACTED_MOONBEAM);
                case ATK_PAVILION_CAGE_DROP -> state.setAndContinue(PAVILION_CAGE_DROP);
                default -> rest(state);
            };
        });
        action.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private Vec3 horizontalLook() {
        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
        return look.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
    }

    private CupolaMoonbeam spawnMoonbeam(ServerLevel server, LivingEntity target, int durationTicks) {
        Optional<EntityType<?>> opt = BuiltInRegistries.ENTITY_TYPE.getOptional(MOONBEAM_ID);
        if (opt.isEmpty()) {
            return null;
        }
        Entity created = opt.get().create(server);
        if (created instanceof CupolaMoonbeam beam) {
            Vec3 origin = CupolaMoonbeam.anchorFor(this);
            Vec3 dir = target != null ? target.getEyePosition().subtract(origin) : getLookAngle();
            if (dir.lengthSqr() < 1e-6) {
                dir = new Vec3(0.0, 0.0, 1.0);
            }
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
            float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
            beam.moveTo(origin.x, origin.y, origin.z);
            beam.configure(this, yaw, pitch, durationTicks);
            server.addFreshEntity(beam);
            return beam;
        }
        return null;
    }

    private class OrbweaverChaseGoal extends Goal {
        OrbweaverChaseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0f, 30.0f);
            getNavigation().moveTo(target, 1.0);
        }
    }

    private class OrbweaverAttackGoal extends Goal {
        private int tick;
        private int duration;

        OrbweaverAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 26.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE && !staying();
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            float roll = random.nextFloat();
            int atk;

            if (dist > 10.5) {
                if (roll < 0.60f) {
                    atk = ATK_REFRACTED_MOONBEAM;
                    duration = MOONBEAM_MAX_TICKS;
                } else {
                    atk = ATK_PAVILION_CAGE_DROP;
                    duration = CAGE_DROP_TICKS;
                }
            } else {
                if (roll < 0.28f) {
                    atk = ATK_ARCH_SKEWER;
                    duration = ARCH_SKEWER_TICKS;
                } else if (roll < 0.48f) {
                    atk = ATK_BALUSTRADE_SWEEP;
                    duration = BALUSTRADE_SWEEP_TICKS;
                } else if (roll < 0.68f) {
                    atk = ATK_BALUSTRADE_SWEEP_RIGHT;
                    duration = BALUSTRADE_SWEEP_TICKS;
                } else if (roll < 0.84f) {
                    atk = ATK_PAVILION_CAGE_DROP;
                    duration = CAGE_DROP_TICKS;
                } else {
                    atk = ATK_REFRACTED_MOONBEAM;
                    duration = MOONBEAM_MAX_TICKS;
                }
            }

            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            endActiveBeam();
            triggerAttack(ATK_NONE);
            attackCooldown = 24 + random.nextInt(18);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            tick++;
            entityData.set(DATA_ATTACK_TICK, tick);
            LivingEntity target = getTarget();
            int atk = activeAttack();
            boolean aiming = switch (atk) {
                case ATK_ARCH_SKEWER -> tick <= 6 || tick >= 12 && tick <= 14;
                case ATK_BALUSTRADE_SWEEP, ATK_BALUSTRADE_SWEEP_RIGHT -> tick <= 9;
                case ATK_REFRACTED_MOONBEAM -> true;
                default -> tick < 16;
            };
            if (target != null && aiming) {
                float speed = atk == ATK_REFRACTED_MOONBEAM && tick >= 20 ? 10.0f : 30.0f;
                getLookControl().setLookAt(target, speed, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }

            switch (atk) {
                case ATK_ARCH_SKEWER -> {
                    if (tick == 11 || tick == 19 || tick == 32) {
                        boolean finisher = tick == 32;
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.4f, finisher ? 0.65f : 0.9f);
                        Vec3 look = horizontalLook();
                        Vec3 center = position().add(look.x * 4.2, 0.0, look.z * 4.2);
                        AABB box = new AABB(center, center).inflate(finisher ? 4.5 : 3.5, 3.0, finisher ? 4.5 : 3.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, CupolaOrbweaver.this::strikes)) {
                            e.hurt(damageSources().mobAttack(CupolaOrbweaver.this), finisher ? 16.0f : 10.0f);
                            e.push(look.x * (finisher ? 1.4 : 0.7), finisher ? 0.45 : 0.2, look.z * (finisher ? 1.4 : 0.7));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_BALUSTRADE_SWEEP, ATK_BALUSTRADE_SWEEP_RIGHT -> {
                    if (tick == 14 || tick == 17 || tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2f, 0.9f);
                        Vec3 look = horizontalLook();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5), CupolaOrbweaver.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 64.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.25)) {
                                e.hurt(damageSources().mobAttack(CupolaOrbweaver.this), 9.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.15, 0.3, push.z * 1.15);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_REFRACTED_MOONBEAM -> {
                    if (tick == 11) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6f, 1.15f);
                        activeBeam = spawnMoonbeam(server, target, MOONBEAM_MAX_TICKS - 13);
                    }
                    if (tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.8f, 1.3f);
                    }
                    if (activeBeam != null && activeBeam.isAlive() && target != null) {
                        Vec3 dir = target.getEyePosition().subtract(CupolaMoonbeam.anchorFor(CupolaOrbweaver.this));
                        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
                        activeBeam.aimAt(yaw, pitch);
                    } else if (activeBeam == null && tick >= 20 && tick <= MOONBEAM_MAX_TICKS - 4 && (tick - 20) % 4 == 0) {
                        Vec3 origin = CupolaMoonbeam.anchorFor(CupolaOrbweaver.this);
                        Vec3 dir = target != null ? target.getEyePosition().subtract(origin).normalize() : getLookAngle().normalize();
                        double range = 26.0;
                        AABB beamBox = new AABB(origin, origin.add(dir.scale(range))).inflate(2.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, beamBox, CupolaOrbweaver.this::strikes)) {
                            Vec3 toEntity = e.getBoundingBox().getCenter().subtract(origin);
                            double proj = toEntity.dot(dir);
                            if (proj > 0.0 && proj <= range && origin.add(dir.scale(proj)).distanceToSqr(e.getBoundingBox().getCenter()) <= 3.24) {
                                e.hurt(damageSources().indirectMagic(CupolaOrbweaver.this, CupolaOrbweaver.this), 6.0f);
                                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
                            }
                        }
                    }
                    if (tick >= MOONBEAM_MAX_TICKS) {
                        endActiveBeam();
                    }
                }
                case ATK_PAVILION_CAGE_DROP -> {
                    if (tick == 14) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 1.6f, 0.6f);
                        if (target != null) {
                            Vec3 diff = new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ());
                            if (diff.lengthSqr() > 1e-4) {
                                Vec3 dir = diff.normalize();
                                double leap = Mth.clamp(diff.length() * 0.14, 0.35, 1.25);
                                setDeltaMovement(dir.x * leap, 0.65, dir.z * leap);
                                hurtMarked = true;
                            }
                        }
                    }
                    if (tick == 33) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5f, 0.75f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5), CupolaOrbweaver.this::strikes)) {
                            e.hurt(damageSources().mobAttack(CupolaOrbweaver.this), 17.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.5, 0.6, push.z * 1.5);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
