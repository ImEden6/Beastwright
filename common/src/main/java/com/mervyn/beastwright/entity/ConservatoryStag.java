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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ConservatoryStag extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_ANTLER_CHARGE = 1;
    public static final int ATK_HOOF_SLAM = 2;
    public static final int ATK_ANTLER_CLEAVE = 3;
    public static final int ATK_SOLAR_BEAM = 4;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/conservatory_stag/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("trot_walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("greenhouse_shatter_death");
    private static final RawAnimation ANTLER_CHARGE = RawAnimation.begin().thenLoop("antler_charge");
    private static final RawAnimation HOOF_SLAM = RawAnimation.begin().thenPlay("hoof_rearing_slam");
    private static final RawAnimation ANTLER_CLEAVE = RawAnimation.begin().thenPlay("antler_sweep_cleave");
    private static final RawAnimation SOLAR_BEAM = RawAnimation.begin().thenPlay("solarium_bloom_beam");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("head", 1.3f, 1.4f, 0.0, 5.0, 2.6),
            new BossPart.Shape("neck", 1.0f, 1.2f, 0.0, 4.1, 1.9)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;

    public ConservatoryStag(EntityType<? extends ConservatoryStag> type, Level level) {
        super(type, level);
        this.xpReward = 150;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 260.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 13.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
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
        goalSelector.addGoal(1, new StagAttackGoal());
        goalSelector.addGoal(2, new StagChaseGoal());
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
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.5f, 0.7f);
        }
        if (deathTicks == 38) {
            playSound(SoundEvents.GLASS_BREAK, 1.8f, 0.75f);
        }
        if (deathTicks >= 76 && !level().isClientSide() && !isRemoved()) {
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
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ConservatoryStag> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<ConservatoryStag> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_ANTLER_CHARGE -> state.setAndContinue(ANTLER_CHARGE);
                case ATK_HOOF_SLAM -> state.setAndContinue(HOOF_SLAM);
                case ATK_ANTLER_CLEAVE -> state.setAndContinue(ANTLER_CLEAVE);
                case ATK_SOLAR_BEAM -> state.setAndContinue(SOLAR_BEAM);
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

    private class StagChaseGoal extends Goal {
        StagChaseGoal() {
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

    private class StagAttackGoal extends Goal {
        private int tick;
        private int duration;
        private Vec3 chargeDir = new Vec3(0.0, 0.0, 1.0);
        private final Set<Integer> chargeHits = new HashSet<>();

        StagAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 20.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE;
        }

        @Override
        public void start() {
            getNavigation().stop();
            chargeHits.clear();
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            int atk;
            if (dist > 8.5) {
                if (random.nextFloat() < 0.55f) {
                    atk = ATK_ANTLER_CHARGE;
                    duration = 36;
                } else {
                    atk = ATK_SOLAR_BEAM;
                    duration = 68;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.30f) {
                    atk = ATK_ANTLER_CLEAVE;
                    duration = 44;
                } else if (roll < 0.58f) {
                    atk = ATK_HOOF_SLAM;
                    duration = 52;
                } else if (roll < 0.80f) {
                    atk = ATK_ANTLER_CHARGE;
                    duration = 36;
                } else {
                    atk = ATK_SOLAR_BEAM;
                    duration = 68;
                }
            }
            Vec3 aim = target != null
                    ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                    : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
            chargeDir = aim.lengthSqr() > 1e-4 ? aim.normalize() : new Vec3(0.0, 0.0, 1.0);
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 26 + random.nextInt(18);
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
            if (target != null) {
                if (atk == ATK_SOLAR_BEAM && tick <= 56) {
                    float turn = tick < 20 ? 30.0f : 8.0f;
                    getLookControl().setLookAt(target, turn, turn);
                } else if (atk != ATK_ANTLER_CHARGE && tick < (atk == ATK_ANTLER_CLEAVE ? 13 : 20)) {
                    getLookControl().setLookAt(target, 30.0f, 30.0f);
                } else if (atk == ATK_ANTLER_CHARGE && tick <= 5) {
                    getLookControl().setLookAt(target, 30.0f, 30.0f);
                    Vec3 aim = new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ());
                    if (aim.lengthSqr() > 1e-4) {
                        chargeDir = aim.normalize();
                    }
                }
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (atk) {
                case ATK_ANTLER_CHARGE -> {
                    if (tick == 1) {
                        chargeHits.clear();
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3f, 0.9f);
                    }
                    if (tick >= 5 && tick <= 34) {
                        if (tick % 8 == 0) {
                            server.playSound(null, getX(), getY(), getZ(), SoundEvents.HORSE_GALLOP, SoundSource.HOSTILE, 1.4f, 0.7f);
                        }
                        setYRot((float) (Mth.atan2(chargeDir.z, chargeDir.x) * (180.0 / Math.PI)) - 90.0f);
                        yBodyRot = getYRot();
                        setYHeadRot(getYRot());
                        setDeltaMovement(chargeDir.x * 0.92, getDeltaMovement().y, chargeDir.z * 0.92);
                        hurtMarked = true;
                        AABB trampleBox = getBoundingBox().inflate(1.6, 0.8, 1.6).move(chargeDir.x * 1.2, 0.0, chargeDir.z * 1.2);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, trampleBox, ConservatoryStag.this::strikes)) {
                            if (chargeHits.add(e.getId())) {
                                e.hurt(damageSources().mobAttack(ConservatoryStag.this), 15.0f);
                                e.push(chargeDir.x * 1.6, 0.55, chargeDir.z * 1.6);
                                e.hurtMarked = true;
                                server.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.4f, 0.75f);
                            }
                        }
                    }
                }
                case ATK_HOOF_SLAM -> {
                    if (tick == 40) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.55f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        Vec3 fwd = look.lengthSqr() > 1e-4 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
                        Vec3 center = position().add(fwd.x * 2.0, 0.0, fwd.z * 2.0);
                        AABB box = new AABB(center, center).inflate(6.0, 3.5, 6.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, ConservatoryStag.this::strikes)) {
                            e.hurt(damageSources().mobAttack(ConservatoryStag.this), 16.0f);
                            Vec3 diff = e.position().subtract(center);
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : fwd;
                            e.push(push.x * 1.45, 0.6, push.z * 1.45);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_ANTLER_CLEAVE -> {
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.5f, 0.75f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6f, 0.65f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0), ConservatoryStag.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 42.25 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.2)) {
                                e.hurt(damageSources().mobAttack(ConservatoryStag.this), 14.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.4, 0.4, push.z * 1.4);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_SOLAR_BEAM -> {
                    if (tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 1.1f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.5f, 0.75f);
                    }
                    if (tick >= 20 && tick <= 56 && tick % 4 == 0) {
                        if (tick % 12 == 0) {
                            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.4f, 1.3f);
                        }
                        Vec3 origin = getEyePosition();
                        Vec3 dir = getLookAngle().normalize();
                        double range = 18.0;
                        Vec3 end = origin.add(dir.scale(range));
                        AABB search = new AABB(origin, end).inflate(2.2);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, search, ConservatoryStag.this::strikes)) {
                            Vec3 toEntity = e.getBoundingBox().getCenter().subtract(origin);
                            double proj = Mth.clamp(toEntity.dot(dir), 0.0, range);
                            Vec3 closest = origin.add(dir.scale(proj));
                            if (closest.distanceToSqr(e.getBoundingBox().getCenter()) <= 3.24) {
                                e.hurt(damageSources().mobAttack(ConservatoryStag.this), 5.0f);
                                e.igniteForSeconds(3.0f);
                                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                            }
                        }
                    }
                }
            }
        }
    }
}
