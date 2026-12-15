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

public class BelfryColossus extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_SPIRE_SLAM = 1;
    public static final int ATK_GRAPPLE_SWEEP = 2;
    public static final int ATK_BELL_TOLL = 3;
    public static final int ATK_FORTRESS = 4;
    public static final int ATK_QUAKE_STOMP = 5;
    public static final int ATK_BEAM_BARRAGE = 6;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(BelfryColossus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(BelfryColossus.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/belfry_colossus/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("scuttle_walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("crumble_death");
    private static final RawAnimation SPIRE_SLAM = RawAnimation.begin().thenPlay("spire_ram_slam");
    private static final RawAnimation GRAPPLE_SWEEP = RawAnimation.begin().thenPlay("grapple_sweep");
    private static final RawAnimation BELL_TOLL = RawAnimation.begin().thenPlay("bell_toll_shockwave");
    private static final RawAnimation FORTRESS = RawAnimation.begin().thenPlay("fortress_retreat");
    private static final RawAnimation QUAKE_STOMP = RawAnimation.begin().thenPlay("rubble_quake_stomp");
    private static final RawAnimation BEAM_BARRAGE = RawAnimation.begin().thenPlay("belfry_beam_barrage");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("tower", 3.4f, 3.0f, 0.0, 5.6, -1.8),
            new BossPart.Shape("spire", 2.6f, 2.9f, 0.0, 8.5, -2.7),
            new BossPart.Shape("rear", 3.6f, 3.2f, 0.0, 2.4, -1.6),
            new BossPart.Shape("crusher", 2.2f, 1.5f, -3.0, 1.8, 4.6),
            new BossPart.Shape("crusher_tip", 1.8f, 1.4f, -2.9, 1.8, 6.2),
            new BossPart.Shape("grapple", 1.4f, 1.1f, 2.8, 1.8, 4.8)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;

    public BelfryColossus(EntityType<? extends BelfryColossus> type, Level level) {
        super(type, level);
        this.xpReward = 180;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 340.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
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
        goalSelector.addGoal(1, new BelfryAttackGoal());
        goalSelector.addGoal(2, new BelfryChaseGoal());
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

    private Vec3 barrageAim() {
        return Vec3.directionFromRotation(getXRot(), getYHeadRot());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && DATA_ATTACK_TICK.equals(key) && entityData.get(DATA_ATTACK_TICK) == 52 && activeAttack() == ATK_BEAM_BARRAGE) {
            ClientFxBridge.onParticleKeyframe(this, "amber_beam_fire", "window_beam_front", this::barrageAim);
            ClientFxBridge.onParticleKeyframe(this, "amber_beam_fire_side", "window_beam_front", this::barrageAim);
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
    public boolean hurt(DamageSource source, float amount) {
        if (activeAttack() == ATK_FORTRESS && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 0.2f;
        }
        return super.hurt(source, amount);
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
        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.BELL_RESONATE, 1.8f, 0.55f);
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.5f, 0.5f);
        }
        if (deathTicks == 30) {
            playSound(SoundEvents.DEEPSLATE_BRICKS_BREAK, 1.8f, 0.5f);
            playSound(SoundEvents.ANVIL_LAND, 1.5f, 0.45f);
        }
        if (deathTicks >= 60 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BELL_RESONATE;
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
        AnimationController<BelfryColossus> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<BelfryColossus> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_SPIRE_SLAM -> state.setAndContinue(SPIRE_SLAM);
                case ATK_GRAPPLE_SWEEP -> state.setAndContinue(GRAPPLE_SWEEP);
                case ATK_BELL_TOLL -> state.setAndContinue(BELL_TOLL);
                case ATK_FORTRESS -> state.setAndContinue(FORTRESS);
                case ATK_QUAKE_STOMP -> state.setAndContinue(QUAKE_STOMP);
                case ATK_BEAM_BARRAGE -> state.setAndContinue(BEAM_BARRAGE);
                default -> PlayState.STOP;
            };
        });
        action.setParticleKeyframeHandler(e -> {
            String effect = e.getKeyframeData().getEffect();
            boolean beam = effect.startsWith("amber_beam_fire");
            ClientFxBridge.onParticleKeyframe(this, effect, beam ? "window_beam_front" : e.getKeyframeData().getLocator(), beam ? this::barrageAim : () -> null);
        });
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private class BelfryChaseGoal extends Goal {
        BelfryChaseGoal() {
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

    private class BelfryAttackGoal extends Goal {
        private int tick;
        private int duration;

        BelfryAttackGoal() {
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
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            int atk;
            if (dist > 9.0) {
                float roll = random.nextFloat();
                if (roll < 0.65f) {
                    atk = ATK_BEAM_BARRAGE;
                    duration = 64;
                } else {
                    atk = ATK_BELL_TOLL;
                    duration = 52;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.22f) {
                    atk = ATK_SPIRE_SLAM;
                    duration = 44;
                } else if (roll < 0.44f) {
                    atk = ATK_GRAPPLE_SWEEP;
                    duration = 38;
                } else if (roll < 0.62f) {
                    atk = ATK_BELL_TOLL;
                    duration = 52;
                } else if (roll < 0.76f) {
                    atk = ATK_FORTRESS;
                    duration = 60;
                } else if (roll < 0.90f) {
                    atk = ATK_QUAKE_STOMP;
                    duration = 48;
                } else {
                    atk = ATK_BEAM_BARRAGE;
                    duration = 64;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 26 + random.nextInt(20);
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
            int lock = atk == ATK_BEAM_BARRAGE ? 52 : atk == ATK_GRAPPLE_SWEEP ? 10 : 17;
            if (target != null && tick <= lock) {
                float turn = atk == ATK_BEAM_BARRAGE && tick > 11 ? 0.8f : 30.0f;
                getLookControl().setLookAt(target, turn, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (atk) {
                case ATK_SPIRE_SLAM -> {
                    if (tick == 21) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.3f, 0.6f);
                        Vec3 look = getLookAngle();
                        Vec3 center = position().add(look.x * 3.0, 0.0, look.z * 3.0);
                        AABB box = new AABB(center, center).inflate(5.5, 3.5, 5.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, BelfryColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(BelfryColossus.this), 17.0f);
                            Vec3 push = e.position().subtract(center);
                            Vec3 dir = push.horizontalDistanceSqr() > 1e-4 ? new Vec3(push.x, 0.0, push.z).normalize() : new Vec3(look.x, 0.0, look.z).normalize();
                            e.push(dir.x * 1.4, 0.5, dir.z * 1.4);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_GRAPPLE_SWEEP -> {
                    if (tick == 15) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.6f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.55f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5), BelfryColossus.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 49.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.15)) {
                                e.hurt(damageSources().mobAttack(BelfryColossus.this), 14.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.6, 0.4, push.z * 1.6);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_BELL_TOLL -> {
                    if (tick == 19 || tick == 35) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0f, tick == 19 ? 0.6f : 0.48f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.6f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(9.0), BelfryColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(BelfryColossus.this), 11.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.3, 0.35, push.z * 1.3);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_FORTRESS -> {
                    if (tick == 13) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.5f, 0.5f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0), BelfryColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(BelfryColossus.this), 10.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.8, 0.5, push.z * 1.8);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_QUAKE_STOMP -> {
                    if (tick == 23) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.DEEPSLATE_BRICKS_BREAK, SoundSource.HOSTILE, 1.8f, 0.55f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5), BelfryColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(BelfryColossus.this), 16.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.5, 0.75, push.z * 1.5);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_BEAM_BARRAGE -> {
                    if (tick == 16) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 0.7f);
                    }
                    if (tick >= 16 && tick <= 52 && (tick - 16) % 4 == 0) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.2f, 0.65f);
                        Vec3 origin = new Vec3(getX(), getY() + getBbHeight() * 0.65, getZ());
                        Vec3 dir = getLookAngle().normalize();
                        double range = 20.0;
                        Vec3 end = origin.add(dir.scale(range));
                        AABB searchBox = new AABB(origin, end).inflate(2.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, searchBox, BelfryColossus.this::strikes)) {
                            Vec3 toEntity = e.getBoundingBox().getCenter().subtract(origin);
                            double proj = toEntity.dot(dir);
                            if (proj >= 0.0 && proj <= range) {
                                Vec3 closest = origin.add(dir.scale(proj));
                                if (closest.distanceToSqr(e.getBoundingBox().getCenter()) <= 3.24) {
                                    e.hurt(damageSources().indirectMagic(BelfryColossus.this, BelfryColossus.this), 5.0f);
                                    e.push(dir.x * 0.35, 0.12, dir.z * 0.35);
                                    e.hurtMarked = true;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
