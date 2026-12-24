package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.registry.BWSounds;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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

public class PrimaMarionette extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_RAPIER_LUNGE = 1;
    public static final int ATK_LACE_PARRY = 2;
    public static final int ATK_GAROTTE_SWEEP = 3;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(PrimaMarionette.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(PrimaMarionette.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/prima_marionette/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_en_pointe");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("parasol_glide");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("unstrung_curtsy_death");
    private static final RawAnimation RAPIER_LUNGE = RawAnimation.begin().thenPlay("curtsy_rapier_lunge");
    private static final RawAnimation LACE_PARRY = RawAnimation.begin().thenPlay("lace_bloom_parry");
    private static final RawAnimation GAROTTE_SWEEP = RawAnimation.begin().thenPlay("pirouette_garotte_sweep");
    private static final Gait GAIT = new Gait(BWSounds.PRIMA_MARIONETTE_STEP, 40, 38);

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("shoulders", 2.0f, 1.4f, 0.0, 3.5, 0.0),
            new BossPart.Shape("head", 1.2f, 1.8f, 0.0, 4.8, -0.2),
            new BossPart.Shape("skirt", 2.6f, 2.4f, 0.0, 0.9, -0.1)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 25;
    private int deathTicks;

    public PrimaMarionette(EntityType<? extends PrimaMarionette> type, Level level) {
        super(type, level);
        this.xpReward = 120;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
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
        goalSelector.addGoal(1, new PrimaAttackGoal());
        goalSelector.addGoal(2, new PrimaChaseGoal());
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
    public boolean strikes(LivingEntity e) {
        return !(e instanceof HarlequinMarionette) && super.strikes(e);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.5);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (activeAttack() == ATK_LACE_PARRY) {
            int atkTick = entityData.get(DATA_ATTACK_TICK);
            if (atkTick >= 6 && atkTick <= 36) {
                playSound(BWSounds.PRIMA_MARIONETTE_PARRY.get(), 1.2f, 1.0f);
                return super.hurt(source, amount * 0.4f);
            }
        }
        return super.hurt(source, amount);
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
        if (deathTicks == 34) {
            playSound(BWSounds.PRIMA_MARIONETTE_COLLAPSE.get(), 1.2f, 1.0f);
        }
        if (deathTicks >= 68 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return BWSounds.PRIMA_MARIONETTE_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BWSounds.PRIMA_MARIONETTE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BWSounds.PRIMA_MARIONETTE_DEATH.get();
    }

    @Override
    protected Gait gait() {
        return GAIT;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        WalkController<PrimaMarionette> move = new WalkController<>(this, List.of(WALK), state -> {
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

        AnimationController<PrimaMarionette> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_RAPIER_LUNGE -> state.setAndContinue(RAPIER_LUNGE);
                case ATK_LACE_PARRY -> state.setAndContinue(LACE_PARRY);
                case ATK_GAROTTE_SWEEP -> state.setAndContinue(GAROTTE_SWEEP);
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

    private class PrimaChaseGoal extends Goal {
        PrimaChaseGoal() {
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

    private class PrimaAttackGoal extends Goal {
        private int tick;
        private int duration;

        PrimaAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 14.0;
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
            if (dist > 6.5) {
                atk = ATK_RAPIER_LUNGE;
                duration = 44;
            } else {
                float roll = random.nextFloat();
                if (roll < 0.36f) {
                    atk = ATK_RAPIER_LUNGE;
                    duration = 44;
                } else if (roll < 0.68f) {
                    atk = ATK_GAROTTE_SWEEP;
                    duration = 48;
                } else {
                    atk = ATK_LACE_PARRY;
                    duration = 52;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 22 + random.nextInt(18);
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
            if (target != null && tick < (activeAttack() == ATK_RAPIER_LUNGE ? 13 : 16)) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_RAPIER_LUNGE -> {
                    if (tick == 13) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.PRIMA_MARIONETTE_LUNGE.get(), SoundSource.HOSTILE, 1.3f, 1.0f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : new Vec3(0.0, 0.0, 1.0);
                        double speed = Mth.clamp(dist * 0.16, 0.75, 1.45);
                        setDeltaMovement(dir.x * speed, 0.12, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.PRIMA_MARIONETTE_RAPIER.get(), SoundSource.HOSTILE, 1.5f, 1.0f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        Vec3 center = position().add(look.x * 2.2, 0.0, look.z * 2.2);
                        AABB box = new AABB(center, center).inflate(2.8, 2.2, 2.8);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, PrimaMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PrimaMarionette.this), 12.0f);
                            e.push(look.x * 1.1, 0.25, look.z * 1.1);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_LACE_PARRY -> {
                    if (tick == 8) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.PRIMA_MARIONETTE_GUARD.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
                    }
                    if (tick == 40) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.PRIMA_MARIONETTE_RIPOSTE.get(), SoundSource.HOSTILE, 1.6f, 1.0f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0), PrimaMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PrimaMarionette.this), 13.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.35, 0.4, push.z * 1.35);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_GAROTTE_SWEEP -> {
                    if (tick == 15 || tick == 22 || tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.PRIMA_MARIONETTE_GAROTTE.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
                        boolean finalHit = tick == 29;
                        float dmg = finalHit ? 9.0f : 6.0f;
                        double knockback = finalHit ? 1.1 : 0.4;
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.5), PrimaMarionette.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PrimaMarionette.this), dmg);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * knockback, finalHit ? 0.3 : 0.12, push.z * knockback);
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
