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

public class CathedralColossus extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_ORGAN_CANNON = 1;
    public static final int ATK_THURIBLE_SWEEP = 2;
    public static final int ATK_ORGAN_REQUIEM = 3;
    public static final int ATK_ROSE_BEAM = 4;
    public static final int ATK_SANCTUARY = 5;
    public static final int ATK_NAVE_STOMP = 6;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(CathedralColossus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(CathedralColossus.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/cathedral_colossus/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("scuttle_walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("cathedral_collapse_death");
    private static final RawAnimation ORGAN_CANNON = RawAnimation.begin().thenPlay("organ_cannon_slam");
    private static final RawAnimation THURIBLE_SWEEP = RawAnimation.begin().thenPlay("thurible_flail_sweep");
    private static final RawAnimation ORGAN_REQUIEM = RawAnimation.begin().thenPlay("pipe_organ_requiem");
    private static final RawAnimation ROSE_BEAM = RawAnimation.begin().thenPlay("rose_window_beam");
    private static final RawAnimation SANCTUARY = RawAnimation.begin().thenLoop("sanctuary_fortress");
    private static final RawAnimation NAVE_STOMP = RawAnimation.begin().thenPlay("nave_quake_stomp");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("nave", 3.6f, 3.0f, 0.0, 5.6, -1.4),
            new BossPart.Shape("organ", 2.4f, 2.8f, 0.0, 8.6, -3.0),
            new BossPart.Shape("rear", 3.6f, 3.2f, 0.0, 2.4, -1.6),
            new BossPart.Shape("organ_claw", 2.2f, 1.5f, -3.0, 1.8, 4.2),
            new BossPart.Shape("organ_claw_tip", 1.8f, 1.5f, -2.9, 1.8, 5.6),
            new BossPart.Shape("censer_claw", 1.6f, 1.6f, 2.8, 1.9, 4.8)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;

    public CathedralColossus(EntityType<? extends CathedralColossus> type, Level level) {
        super(type, level);
        this.xpReward = 200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 360.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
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
        goalSelector.addGoal(1, new CathedralAttackGoal());
        goalSelector.addGoal(2, new CathedralChaseGoal());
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
        if (activeAttack() == ATK_SANCTUARY) {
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
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.8f, 0.45f);
            playSound(SoundEvents.BELL_RESONATE, 1.6f, 0.5f);
        }
        if (deathTicks == 38) {
            playSound(SoundEvents.ANVIL_LAND, 1.6f, 0.45f);
        }
        if (deathTicks >= 76 && !level().isClientSide() && !isRemoved()) {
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
        AnimationController<CathedralColossus> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<CathedralColossus> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_ORGAN_CANNON -> state.setAndContinue(ORGAN_CANNON);
                case ATK_THURIBLE_SWEEP -> state.setAndContinue(THURIBLE_SWEEP);
                case ATK_ORGAN_REQUIEM -> state.setAndContinue(ORGAN_REQUIEM);
                case ATK_ROSE_BEAM -> state.setAndContinue(ROSE_BEAM);
                case ATK_SANCTUARY -> state.setAndContinue(SANCTUARY);
                case ATK_NAVE_STOMP -> state.setAndContinue(NAVE_STOMP);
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

    private Vec3 horizontalLook() {
        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
        return look.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
    }

    private class CathedralChaseGoal extends Goal {
        CathedralChaseGoal() {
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

    private class CathedralAttackGoal extends Goal {
        private int tick;
        private int duration;

        CathedralAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 24.0;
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
            float roll = random.nextFloat();
            if (dist > 9.5) {
                if (roll < 0.45f) {
                    atk = ATK_ROSE_BEAM;
                    duration = 68;
                } else if (roll < 0.80f) {
                    atk = ATK_ORGAN_REQUIEM;
                    duration = 72;
                } else {
                    atk = ATK_SANCTUARY;
                    duration = 60;
                }
            } else {
                if (roll < 0.22f) {
                    atk = ATK_ORGAN_CANNON;
                    duration = 48;
                } else if (roll < 0.44f) {
                    atk = ATK_THURIBLE_SWEEP;
                    duration = 44;
                } else if (roll < 0.64f) {
                    atk = ATK_NAVE_STOMP;
                    duration = 50;
                } else if (roll < 0.78f) {
                    atk = ATK_ORGAN_REQUIEM;
                    duration = 72;
                } else if (roll < 0.90f) {
                    atk = ATK_ROSE_BEAM;
                    duration = 68;
                } else {
                    atk = ATK_SANCTUARY;
                    duration = 60;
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
            if (target != null && (tick < (atk == ATK_THURIBLE_SWEEP ? 9 : 18) || (atk == ATK_ROSE_BEAM && tick <= 54))) {
                float speed = atk == ATK_ROSE_BEAM && tick >= 17 ? 12.0f : 30.0f;
                getLookControl().setLookAt(target, speed, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (atk) {
                case ATK_ORGAN_CANNON -> {
                    if (tick == 21) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.4f, 0.55f);
                        Vec3 look = horizontalLook();
                        Vec3 center = position().add(look.x * 3.0, 0.0, look.z * 3.0);
                        AABB box = new AABB(center, center).inflate(5.5, 3.5, 5.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, CathedralColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(CathedralColossus.this), 16.0f);
                            Vec3 push = e.position().subtract(center);
                            Vec3 dir = push.horizontalDistanceSqr() > 1e-4 ? new Vec3(push.x, 0.0, push.z).normalize() : look;
                            e.push(dir.x * 1.4, 0.5, dir.z * 1.4);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_THURIBLE_SWEEP -> {
                    if (tick == 13 || tick == 16 || tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.2f, 0.75f);
                        Vec3 look = horizontalLook();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5), CathedralColossus.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 49.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.2)) {
                                e.hurt(damageSources().mobAttack(CathedralColossus.this), 9.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.1, 0.3, push.z * 1.1);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_ORGAN_REQUIEM -> {
                    if (tick == 16 || tick == 22 || tick == 29 || tick == 54) {
                        double radius = tick == 16 ? 8.0 : (tick == 22 ? 10.0 : 12.0);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.4f, 0.65f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.6f, 0.6f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), CathedralColossus.this::strikes)) {
                            double dist = e.distanceTo(CathedralColossus.this);
                            if (dist <= radius + 2.0) {
                                e.hurt(damageSources().sonicBoom(CathedralColossus.this), 10.0f);
                                Vec3 diff = e.position().subtract(position());
                                Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                                e.push(push.x * 1.2, 0.35, push.z * 1.2);
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_ROSE_BEAM -> {
                    if (tick >= 17 && tick <= 54) {
                        if (tick == 17) {
                            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 0.7f);
                        }
                        if ((tick - 17) % 4 == 0) {
                            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 1.2f, 1.2f);
                            Vec3 origin = new Vec3(getX(), getY() + getBbHeight() * 0.65, getZ());
                            Vec3 dir = getLookAngle().normalize();
                            double range = 22.0;
                            AABB beamBox = new AABB(origin, origin.add(dir.scale(range))).inflate(2.5);
                            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, beamBox, CathedralColossus.this::strikes)) {
                                Vec3 toEntity = e.getBoundingBox().getCenter().subtract(origin);
                                double proj = toEntity.dot(dir);
                                if (proj > 0.0 && proj <= range) {
                                    Vec3 closest = origin.add(dir.scale(proj));
                                    if (closest.distanceToSqr(e.getBoundingBox().getCenter()) <= 4.0) {
                                        e.hurt(damageSources().indirectMagic(CathedralColossus.this, CathedralColossus.this), 5.0f);
                                    }
                                }
                            }
                        }
                    }
                }
                case ATK_SANCTUARY -> {
                    if (tick == 1) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6f, 0.6f);
                    }
                    if (tick == 30) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.8f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.5f, 0.8f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.0), CathedralColossus.this::strikes)) {
                            e.hurt(damageSources().indirectMagic(CathedralColossus.this, CathedralColossus.this), 12.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.5, 0.45, push.z * 1.5);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_NAVE_STOMP -> {
                    if (tick == 25) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.45f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.55f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5), CathedralColossus.this::strikes)) {
                            e.hurt(damageSources().mobAttack(CathedralColossus.this), 18.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.6, 0.7, push.z * 1.6);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
