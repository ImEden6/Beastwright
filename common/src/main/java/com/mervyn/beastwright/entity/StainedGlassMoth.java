package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

public class StainedGlassMoth extends Monster implements GeoEntity {

    public static final int ATK_NONE = 0;
    public static final int ATK_GALE_CLAP = 1;
    public static final int ATK_PRISM_FLARE = 2;
    public static final int ATK_DIVE_SWEEP = 3;
    public static final int ATK_DUST_SPIRAL = 4;
    public static final int ATK_TORNADO_FLURRY = 5;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(StainedGlassMoth.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(StainedGlassMoth.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/stained_glass_moth/boss"));
    private static final ResourceKey<LootTable> NIGHT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "entities/stained_glass_moth_night"));

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_nocturnal_hover");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("glide_prowl");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("shattered_glass_death");
    private static final RawAnimation GALE_CLAP = RawAnimation.begin().thenPlay("gale_wing_clap");
    private static final RawAnimation GALE_CLAP_LOOP = RawAnimation.begin().thenLoop("gale_wing_clap");
    private static final RawAnimation PRISM_FLARE = RawAnimation.begin().thenPlay("rose_prism_flare");
    private static final RawAnimation DIVE_SWEEP = RawAnimation.begin().thenPlay("lantern_dive_sweep");
    private static final RawAnimation DUST_SPIRAL = RawAnimation.begin().thenPlay("moth_dust_spiral");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private boolean nightSpawn;
    private int attackCooldown = 30;
    private int deathTicks;
    private MothPrismBeam activeBeam;

    public StainedGlassMoth(EntityType<? extends StainedGlassMoth> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MothAttackGoal());
        goalSelector.addGoal(2, new MothOrbitGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void setNightSpawn(boolean night) {
        this.nightSpawn = night;
    }

    public boolean isNightSpawn() {
        return nightSpawn;
    }

    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return nightSpawn ? NIGHT_LOOT : BOSS_LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return nightSpawn && super.removeWhenFarAway(distance);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.5);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!nightSpawn) {
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!nightSpawn) {
            bossBar.setProgress(getHealth() / getMaxHealth());
        }
        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.GLASS_BREAK, 1.5f, 0.7f);
        }
        if (deathTicks >= 68 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("NightSpawn", nightSpawn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nightSpawn = tag.getBoolean("NightSpawn");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<StainedGlassMoth> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.004) {
                return state.setAndContinue(GLIDE);
            }
            return state.setAndContinue(IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<StainedGlassMoth> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                state.setControllerSpeed(1.0f);
                return PlayState.STOP;
            }
            int atk = activeAttack();
            state.setControllerSpeed(atk == ATK_TORNADO_FLURRY ? 2.4f : 1.0f);
            return switch (atk) {
                case ATK_GALE_CLAP -> state.setAndContinue(GALE_CLAP);
                case ATK_PRISM_FLARE -> state.setAndContinue(PRISM_FLARE);
                case ATK_DIVE_SWEEP -> state.setAndContinue(DIVE_SWEEP);
                case ATK_DUST_SPIRAL -> state.setAndContinue(DUST_SPIRAL);
                case ATK_TORNADO_FLURRY -> state.setAndContinue(GALE_CLAP_LOOP);
                default -> PlayState.STOP;
            };
        });
        action.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private class MothOrbitGoal extends Goal {
        MothOrbitGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            double angle = (tickCount * 0.04) % (Math.PI * 2.0);
            double radius = 7.5;
            double tx = target.getX() + Math.cos(angle) * radius;
            double ty = target.getY() + 3.5 + Math.sin(tickCount * 0.08) * 0.8;
            double tz = target.getZ() + Math.sin(angle) * radius;
            getNavigation().moveTo(tx, ty, tz, 1.1);
            getLookControl().setLookAt(target, 30.0f, 30.0f);
        }
    }

    private class MothAttackGoal extends Goal {
        private int tick;
        private int duration;

        MothAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            double dist = target == null ? 10.0 : distanceTo(target);
            int atk;
            if (dist <= 8.5 && random.nextBoolean()) {
                atk = ATK_GALE_CLAP;
                duration = 44;
            } else if (dist >= 6.0 && random.nextFloat() < 0.30f) {
                atk = ATK_TORNADO_FLURRY;
                duration = 50;
            } else if (dist >= 7.0 && random.nextFloat() < 0.45f) {
                atk = ATK_PRISM_FLARE;
                duration = 52;
            } else if (dist >= 5.0 && random.nextBoolean()) {
                atk = ATK_DIVE_SWEEP;
                duration = 48;
            } else {
                atk = ATK_DUST_SPIRAL;
                duration = 52;
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 35 + random.nextInt(25);
            activeBeam = null;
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
            if (target != null) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_GALE_CLAP -> {
                    if (tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.4f, 0.8f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.0), e -> e != StainedGlassMoth.this && e.isAlive())) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() <= 64.0 && diff.normalize().dot(look) > 0.25) {
                                e.hurt(damageSources().mobAttack(StainedGlassMoth.this), 10.0f);
                                Vec3 push = diff.normalize();
                                e.push(push.x * 1.4, 0.5, push.z * 1.4);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_PRISM_FLARE -> {
                    if (tick == 12) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.2f, 1.4f);
                    }
                    if (tick == 19 && target != null) {
                        MothPrismBeam beam = BWEntities.MOTH_PRISM_BEAM.get().create(server);
                        if (beam != null) {
                            Vec3 origin = MothPrismBeam.anchorFor(StainedGlassMoth.this);
                            Vec3 dir = target.getEyePosition().subtract(origin);
                            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                            float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
                            beam.moveTo(origin.x, origin.y, origin.z);
                            beam.configure(StainedGlassMoth.this, yaw, pitch, 18);
                            server.addFreshEntity(beam);
                            activeBeam = beam;
                        }
                    }
                    if (activeBeam != null && activeBeam.isAlive() && target != null) {
                        Vec3 dir = target.getEyePosition().subtract(MothPrismBeam.anchorFor(StainedGlassMoth.this));
                        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
                        activeBeam.aimAt(yaw, pitch);
                    }
                }
                case ATK_DIVE_SWEEP -> {
                    if (tick >= 17 && tick <= 30 && target != null) {
                        Vec3 dash = target.position().add(0, 1.0, 0).subtract(position()).normalize().scale(0.85);
                        setDeltaMovement(dash);
                        hurtMarked = true;
                        if (tick % 4 == 0) {
                            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5), e -> e != StainedGlassMoth.this && e.isAlive())) {
                                e.hurt(damageSources().mobAttack(StainedGlassMoth.this), 12.0f);
                                e.igniteForTicks(60);
                            }
                        }
                    } else if (tick == 31) {
                        setDeltaMovement(0, 0.35, 0);
                    }
                }
                case ATK_DUST_SPIRAL -> {
                    if (tick == 13 || tick == 21 || tick == 29 || tick == 39) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.2f, 0.9f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0), e -> e != StainedGlassMoth.this && e.isAlive())) {
                            e.hurt(damageSources().magic(), 5.0f);
                            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
                        }
                    }
                }
                case ATK_TORNADO_FLURRY -> {
                    if (tick == 14 || tick == 24 || tick == 34) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.3f, 0.95f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.1f, 1.25f);
                        float fanDeg = tick == 14 ? -35.0f : (tick == 24 ? 0.0f : 35.0f);
                        Vec3 baseDir = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (baseDir.lengthSqr() < 1e-4) {
                            baseDir = new Vec3(0.0, 0.0, 1.0);
                        }
                        Vec3 dir = baseDir.normalize().yRot(fanDeg * Mth.DEG_TO_RAD);
                        MothTornado tornado = BWEntities.MOTH_TORNADO.get().create(server);
                        if (tornado != null) {
                            double spawnY = target != null ? target.getY() : Math.max(getY() - 2.0, server.getMinBuildHeight());
                            tornado.moveTo(getX() + dir.x * 2.0, spawnY, getZ() + dir.z * 2.0);
                            tornado.configure(StainedGlassMoth.this, dir.scale(0.24), MothTornado.DEFAULT_DURATION);
                            server.addFreshEntity(tornado);
                        }
                    }
                }
            }
        }
    }
}
