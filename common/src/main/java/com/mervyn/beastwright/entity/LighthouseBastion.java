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
import net.minecraft.tags.DamageTypeTags;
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

public class LighthouseBastion extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_QUAKE_STOMP = 1;
    public static final int ATK_SNAP_LUNGE = 2;
    public static final int ATK_SOLAR_SWEEP = 3;
    public static final int ATK_FORTIFY = 4;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(LighthouseBastion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(LighthouseBastion.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/lighthouse_bastion/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_tidal_watch");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("breakwater_march");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("sunken_beacon_death");
    private static final RawAnimation QUAKE_STOMP = RawAnimation.begin().thenPlay("pier_quake_stomp");
    private static final RawAnimation SNAP_LUNGE = RawAnimation.begin().thenPlay("harbor_snap_lunge");
    private static final RawAnimation SOLAR_SWEEP = RawAnimation.begin().thenPlay("fresnel_solar_sweep");
    private static final RawAnimation FORTIFY = RawAnimation.begin().thenPlay("bastion_fortify_shell");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("lantern", 1.6f, 2.8f, 0.0, 4.6, -0.25),
            new BossPart.Shape("head", 1.2f, 0.5f, 0.0, 1.0, 2.5),
            new BossPart.Shape("leg_fl", 1.4f, 1.5f, 1.9, 0.0, 2.0),
            new BossPart.Shape("leg_fr", 1.4f, 1.5f, -1.9, 0.0, 2.0),
            new BossPart.Shape("leg_bl", 1.4f, 1.5f, 1.9, 0.0, -2.0),
            new BossPart.Shape("leg_br", 1.4f, 1.5f, -1.9, 0.0, -2.0)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;

    public LighthouseBastion(EntityType<? extends LighthouseBastion> type, Level level) {
        super(type, level);
        this.xpReward = 160;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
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
        goalSelector.addGoal(1, new BastionAttackGoal());
        goalSelector.addGoal(2, new BastionChaseGoal());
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
    public boolean hurt(DamageSource source, float amount) {
        if (activeAttack() == ATK_FORTIFY && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 0.35f;
        }
        return super.hurt(source, amount);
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
            playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 1.5f, 0.6f);
        }
        if (deathTicks == 36) {
            playSound(SoundEvents.ANVIL_LAND, 1.5f, 0.5f);
        }
        if (deathTicks >= 72 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<LighthouseBastion> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<LighthouseBastion> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_QUAKE_STOMP -> state.setAndContinue(QUAKE_STOMP);
                case ATK_SNAP_LUNGE -> state.setAndContinue(SNAP_LUNGE);
                case ATK_SOLAR_SWEEP -> state.setAndContinue(SOLAR_SWEEP);
                case ATK_FORTIFY -> state.setAndContinue(FORTIFY);
                default -> PlayState.STOP;
            };
        });
        action.setParticleKeyframeHandler(e -> {
            String effect = e.getKeyframeData().getEffect();
            float baseYaw = getYRot();
            ClientFxBridge.onParticleKeyframe(this, effect, e.getKeyframeData().getLocator(), effect.equals("solar_beam_burst") ? () -> {
                Vec3 dir = sweepDirection(baseYaw, Mth.clamp(entityData.get(DATA_ATTACK_TICK), 21, 48));
                return new Vec3(dir.x, -0.35, dir.z).normalize();
            } : () -> null);
        });
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private static Vec3 sweepDirection(float baseYaw, int tick) {
        float rad = (baseYaw + Mth.lerp((tick - 21) / 27.0f, -55.0f, 55.0f)) * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
    }

    private class BastionChaseGoal extends Goal {
        BastionChaseGoal() {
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

    private class BastionAttackGoal extends Goal {
        private int tick;
        private int duration;
        private float sweepBaseYaw;

        BastionAttackGoal() {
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
            if (dist > 8.5) {
                if (random.nextFloat() < 0.6f) {
                    atk = ATK_SOLAR_SWEEP;
                    duration = 60;
                } else {
                    atk = ATK_SNAP_LUNGE;
                    duration = 44;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.30f) {
                    atk = ATK_QUAKE_STOMP;
                    duration = 48;
                } else if (roll < 0.58f) {
                    atk = ATK_SNAP_LUNGE;
                    duration = 44;
                } else if (roll < 0.80f) {
                    atk = ATK_SOLAR_SWEEP;
                    duration = 60;
                } else {
                    atk = ATK_FORTIFY;
                    duration = 56;
                }
            }
            tick = 0;
            sweepBaseYaw = getYRot();
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 30 + random.nextInt(20);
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
            if (target != null && tick < 20) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_QUAKE_STOMP -> {
                    if (tick == 25) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.6f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0), LighthouseBastion.this::strikes)) {
                            e.hurt(damageSources().mobAttack(LighthouseBastion.this), 16.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.4, 0.55, push.z * 1.4);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_SNAP_LUNGE -> {
                    if (tick == 16) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3f, 0.7f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : new Vec3(0.0, 0.0, 1.0);
                        double speed = Mth.clamp(dist * 0.14, 0.65, 1.35);
                        setDeltaMovement(dir.x * speed, 0.35, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 23) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.6f, 0.65f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        Vec3 center = position().add(look.x * 3.0, 0.0, look.z * 3.0);
                        AABB box = new AABB(center, center).inflate(3.5, 3.0, 3.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, LighthouseBastion.this::strikes)) {
                            e.hurt(damageSources().mobAttack(LighthouseBastion.this), 15.0f);
                            e.push(look.x * 1.2, 0.4, look.z * 1.2);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_SOLAR_SWEEP -> {
                    if (tick == 20) {
                        sweepBaseYaw = getYRot();
                    }
                    if (tick == 21) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 0.85f);
                    }
                    if (tick >= 21 && tick <= 48 && (tick - 21) % 3 == 0) {
                        Vec3 beamDir = sweepDirection(sweepBaseYaw, tick);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14.0), LighthouseBastion.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 196.0 && (distSqr < 1e-4 || diff.normalize().dot(beamDir) > 0.92)) {
                                e.hurt(damageSources().mobAttack(LighthouseBastion.this), 8.0f);
                                e.igniteForSeconds(3.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : beamDir;
                                e.push(push.x * 0.6, 0.2, push.z * 0.6);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_FORTIFY -> {
                    if (tick == 1) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 1.5f, 0.6f);
                    }
                    if (tick == 19) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.8f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 0.75f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5), LighthouseBastion.this::strikes)) {
                            e.hurt(damageSources().mobAttack(LighthouseBastion.this), 12.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.7, 0.5, push.z * 1.7);
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
