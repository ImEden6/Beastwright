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

public class HarlequinMarionette extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_SHEAR_DASH = 1;
    public static final int ATK_FLURRY_SNIP = 2;
    public static final int ATK_VAULT_POUNCE = 3;
    public static final int ATK_SHEAR_TOSS = 4;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(HarlequinMarionette.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(HarlequinMarionette.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/harlequin_marionette/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_crouch_twitch");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("skitter_sprint");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("tangled_snap_death");
    private static final RawAnimation SHEAR_DASH = RawAnimation.begin().thenPlay("cross_shear_dash");
    private static final RawAnimation FLURRY_SNIP = RawAnimation.begin().thenPlay("flurry_snip_combo");
    private static final RawAnimation VAULT_POUNCE = RawAnimation.begin().thenPlay("wire_vault_pounce");
    private static final RawAnimation SHEAR_TOSS = RawAnimation.begin().thenPlay("tethered_shear_toss");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("shoulders", 1.8f, 1.3f, 0.0, 3.1, 0.0),
            new BossPart.Shape("head", 1.3f, 1.5f, 0.0, 4.3, 0.1)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 20;
    private int deathTicks;

    public HarlequinMarionette(EntityType<? extends HarlequinMarionette> type, Level level) {
        super(type, level);
        this.xpReward = 120;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ARMOR, 5.0)
                .add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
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
        goalSelector.addGoal(1, new HarlequinAttackGoal());
        goalSelector.addGoal(2, new HarlequinChaseGoal());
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
            playSound(SoundEvents.ARMOR_STAND_BREAK, 1.5f, 0.7f);
            playSound(SoundEvents.SHEEP_SHEAR, 1.3f, 0.6f);
        }
        if (deathTicks == 32) {
            playSound(SoundEvents.ARMOR_STAND_FALL, 1.4f, 0.65f);
        }
        if (deathTicks >= 66 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SHEEP_SHEAR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMOR_STAND_BREAK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<HarlequinMarionette> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<HarlequinMarionette> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_SHEAR_DASH -> state.setAndContinue(SHEAR_DASH);
                case ATK_FLURRY_SNIP -> state.setAndContinue(FLURRY_SNIP);
                case ATK_VAULT_POUNCE -> state.setAndContinue(VAULT_POUNCE);
                case ATK_SHEAR_TOSS -> state.setAndContinue(SHEAR_TOSS);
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

    private Vec3 flatLook() {
        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
        return look.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
    }

    private class HarlequinChaseGoal extends Goal {
        HarlequinChaseGoal() {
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

    private class HarlequinAttackGoal extends Goal {
        private int tick;
        private int duration;

        HarlequinAttackGoal() {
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
            double dist = target == null ? 5.0 : distanceTo(target);
            int atk;
            if (dist > 8.5) {
                if (random.nextFloat() < 0.6f) {
                    atk = ATK_VAULT_POUNCE;
                    duration = 48;
                } else {
                    atk = ATK_SHEAR_DASH;
                    duration = 42;
                }
            } else if (dist > 4.7) {
                if (random.nextFloat() < 0.64f) {
                    atk = ATK_SHEAR_DASH;
                    duration = 42;
                } else {
                    atk = ATK_VAULT_POUNCE;
                    duration = 48;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.35f) {
                    atk = ATK_FLURRY_SNIP;
                    duration = 48;
                } else if (roll < 0.65f) {
                    atk = ATK_SHEAR_DASH;
                    duration = 42;
                } else if (roll < 0.85f) {
                    atk = ATK_SHEAR_TOSS;
                    duration = 48;
                } else {
                    atk = ATK_VAULT_POUNCE;
                    duration = 48;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 18 + random.nextInt(14);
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
            int lock = switch (activeAttack()) {
                case ATK_FLURRY_SNIP -> 7;
                case ATK_SHEAR_TOSS -> 12;
                case ATK_SHEAR_DASH -> 13;
                default -> 19;
            };
            if (target != null && tick <= lock) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_SHEAR_DASH -> {
                    if (tick == 10) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4f, 1.35f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : flatLook();
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : flatLook();
                        double speed = Mth.clamp(dist * 0.18, 0.9, 1.65);
                        setDeltaMovement(dir.x * speed, 0.22, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 18) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.6f, 0.8f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.4f, 1.15f);
                        Vec3 look = flatLook();
                        Vec3 center = position().add(look.x * 1.8, 0.0, look.z * 1.8);
                        AABB box = new AABB(center, center).inflate(3.5, 2.5, 3.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, HarlequinMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(HarlequinMarionette.this), 13.0f);
                            e.push(look.x * 0.9, 0.3, look.z * 0.9);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_FLURRY_SNIP -> {
                    if (tick == 12 || tick == 20 || tick == 28 || tick == 36) {
                        if (target != null) {
                            getLookControl().setLookAt(target, 30.0f, 30.0f);
                        }
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.3f, 1.1f + (tick - 12) * 0.015f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.1f, 1.4f);
                        Vec3 look = flatLook();
                        setDeltaMovement(look.x * 0.35, getDeltaMovement().y, look.z * 0.35);
                        hurtMarked = true;
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.2), HarlequinMarionette.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 20.25 && (distSqr < 1e-4 || diff.normalize().dot(look) > 0.0)) {
                                e.invulnerableTime = 0;
                                e.hurt(damageSources().mobAttack(HarlequinMarionette.this), 6.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 0.45, 0.15, push.z * 0.45);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_VAULT_POUNCE -> {
                    if (tick == 12) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 1.2f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : flatLook();
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : flatLook();
                        double speed = Mth.clamp(dist * 0.14, 0.65, 1.55);
                        setDeltaMovement(dir.x * speed, 0.92, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 34) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.4f, 0.85f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.5f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0), HarlequinMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(HarlequinMarionette.this), 14.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.25, 0.5, push.z * 1.25);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_SHEAR_TOSS -> {
                    if (tick == 17 || tick == 21 || tick == 25 || tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.HOSTILE, 1.4f, 0.95f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.3f, 1.25f);
                        Vec3 look = flatLook();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0, 3.0, 5.0), HarlequinMarionette.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 25.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.1)) {
                                e.invulnerableTime = 0;
                                e.hurt(damageSources().mobAttack(HarlequinMarionette.this), 7.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 0.65, 0.2, push.z * 0.65);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
            }
        }
    }
}
