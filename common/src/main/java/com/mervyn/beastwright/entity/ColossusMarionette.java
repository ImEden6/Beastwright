package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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

public class ColossusMarionette extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_OVERHEAD_CRUSH = 1;
    public static final int ATK_CLEAVE = 2;
    public static final int ATK_GROUND_DRIVE = 3;
    public static final int ATK_LEAP_SLAM = 4;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(ColossusMarionette.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(ColossusMarionette.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/colossus_marionette/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_heavy_loom");
    private static final RawAnimation MARCH = RawAnimation.begin().thenLoop("march_stomp");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("unstrung_colossus_death");
    private static final RawAnimation OVERHEAD_CRUSH = RawAnimation.begin().thenPlay("crossbar_overhead_crush");
    private static final RawAnimation CLEAVE = RawAnimation.begin().thenPlay("curtain_call_cleave");
    private static final RawAnimation GROUND_DRIVE = RawAnimation.begin().thenPlay("crux_ground_drive");
    private static final RawAnimation LEAP_SLAM = RawAnimation.begin().thenPlay("juggernaut_leap_slam");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("chest", 2.8f, 2.4f, 0.0, 4.8, 0.0),
            new BossPart.Shape("head", 1.4f, 1.6f, 0.0, 6.9, 0.0)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;

    public ColossusMarionette(EntityType<? extends ColossusMarionette> type, Level level) {
        super(type, level);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 280.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ColossusAttackGoal());
        goalSelector.addGoal(2, new ColossusChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    @Override
    protected List<BossPart.Shape> parts() {
        return PARTS;
    }

    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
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
        return getBoundingBox().inflate(4.0);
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
        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.6f, 0.55f);
        }
        if (deathTicks == 35) {
            playSound(SoundEvents.ANVIL_LAND, 1.4f, 0.5f);
        }
        if (deathTicks >= 72 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.IRON_GOLEM_REPAIR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ColossusMarionette> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(MARCH);
            }
            return state.setAndContinue(IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<ColossusMarionette> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_OVERHEAD_CRUSH -> state.setAndContinue(OVERHEAD_CRUSH);
                case ATK_CLEAVE -> state.setAndContinue(CLEAVE);
                case ATK_GROUND_DRIVE -> state.setAndContinue(GROUND_DRIVE);
                case ATK_LEAP_SLAM -> state.setAndContinue(LEAP_SLAM);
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

    private class ColossusChaseGoal extends Goal {
        ColossusChaseGoal() {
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

    private class ColossusAttackGoal extends Goal {
        private int tick;
        private int duration;
        private Vec3 step = Vec3.ZERO;

        ColossusAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 18.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE;
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            int atk;
            if (dist > 7.5) {
                atk = ATK_LEAP_SLAM;
                duration = 52;
            } else if (dist > 4.2) {
                if (random.nextFloat() < 0.72f) {
                    atk = ATK_OVERHEAD_CRUSH;
                    duration = 56;
                } else {
                    atk = ATK_LEAP_SLAM;
                    duration = 52;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.32f) {
                    atk = ATK_OVERHEAD_CRUSH;
                    duration = 56;
                } else if (roll < 0.64f) {
                    atk = ATK_CLEAVE;
                    duration = 52;
                } else if (roll < 0.88f) {
                    atk = ATK_GROUND_DRIVE;
                    duration = 48;
                } else {
                    atk = ATK_LEAP_SLAM;
                    duration = 52;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 28 + random.nextInt(20);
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
            if (target != null && tick < (activeAttack() == ATK_CLEAVE ? 17 : 20)) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_OVERHEAD_CRUSH -> {
                    if (tick == 30) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 0.65f);
                        Vec3 look = getLookAngle();
                        Vec3 center = position().add(look.x * 2.5, 0.0, look.z * 2.5);
                        AABB box = new AABB(center, center).inflate(5.0, 3.5, 5.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, ColossusMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(ColossusMarionette.this), 16.0f);
                            Vec3 push = e.position().subtract(center);
                            Vec3 dir = push.horizontalDistanceSqr() > 1e-4 ? new Vec3(push.x, 0.0, push.z).normalize() : new Vec3(look.x, 0.0, look.z).normalize();
                            e.push(dir.x * 1.3, 0.45, dir.z * 1.3);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_CLEAVE -> {
                    if (tick == 21) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.6f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.55f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0), ColossusMarionette.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 20.25 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.15)) {
                                e.hurt(damageSources().mobAttack(ColossusMarionette.this), 14.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.5, 0.35, push.z * 1.5);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_GROUND_DRIVE -> {
                    if (tick == 14) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0), ColossusMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(ColossusMarionette.this), 10.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 0.9, 0.3, push.z * 0.9);
                            e.hurtMarked = true;
                        }
                    }
                    if (tick >= 16 && tick < 28) {
                        if (tick == 16) {
                            step = Vec3.ZERO;
                        }
                        if (tick <= 22 && target != null) {
                            Vec3 to = new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ());
                            double gap = to.length();
                            step = gap > 2.5 ? to.scale(Math.min((gap - 2.5) / (28 - tick), 0.6) / gap) : Vec3.ZERO;
                        }
                        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
                        hurtMarked = true;
                    }
                    if (tick == 28) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.7f, 0.75f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.5), ColossusMarionette.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 16.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > 0.1)) {
                                e.hurt(damageSources().mobAttack(ColossusMarionette.this), 13.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 0.7, 0.95, push.z * 0.7);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_LEAP_SLAM -> {
                    if (tick == 13) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.5f, 0.5f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : new Vec3(0.0, 0.0, 1.0);
                        double speed = Mth.clamp(dist * 0.12, 0.55, 1.45);
                        setDeltaMovement(dir.x * speed, 0.85, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 30) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.8f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.6f, 0.5f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5), ColossusMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(ColossusMarionette.this), 18.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.6, 0.65, push.z * 1.6);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
