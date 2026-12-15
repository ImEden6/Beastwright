package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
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

public class VictorianDragon extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_ROAR = 1;
    public static final int ATK_BITE = 2;
    public static final int ATK_TAIL_WHIP = 3;
    public static final int ATK_WING_GUST = 4;
    public static final int ATK_STEAM_BREATH = 5;

    public static final int STATE_GROUNDED = 0;
    public static final int STATE_TAKING_OFF = 1;
    public static final int STATE_AIRBORNE = 2;
    public static final int STATE_LANDING = 3;

    private static final int TAKEOFF_TICKS = 40;
    private static final int LANDING_TICKS = 36;
    private static final int MAX_AIRBORNE_TICKS = 220;
    private static final int MAX_ATTACK_TICKS = 90;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(VictorianDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(VictorianDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLIGHT_STATE = SynchedEntityData.defineId(VictorianDragon.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/victorian_dragon/boss")
    );

    private static final RawAnimation GROUNDED_IDLE = RawAnimation.begin().thenLoop("grounded_idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlayAndHold("takeoff");
    private static final RawAnimation SOARING_FLIGHT = RawAnimation.begin().thenLoop("soaring_flight");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("glide");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlayAndHold("landing");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private static final RawAnimation ROAR = RawAnimation.begin().thenPlay("roar");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("bite");
    private static final RawAnimation TAIL_WHIP = RawAnimation.begin().thenPlay("tail_whip");
    private static final RawAnimation WING_GUST = RawAnimation.begin().thenPlay("wing_gust");
    private static final RawAnimation STEAM_BREATH = RawAnimation.begin().thenPlay("steam_breath");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("snout", 1.6f, 2.0f, 0.0, 5.2, 6.6),
            new BossPart.Shape("head", 2.0f, 2.4f, 0.0, 5.6, 4.6),
            new BossPart.Shape("neck", 1.6f, 2.4f, 0.0, 4.0, 3.1),
            new BossPart.Shape("tail_base", 1.4f, 1.6f, 0.0, 1.8, -3.4),
            new BossPart.Shape("tail", 1.2f, 0.8f, 0.0, 1.8, -4.8),
            new BossPart.Shape("tail_blade", 2.6f, 1.7f, 0.0, 1.8, -8.9)
    );
    private static final List<BossPart.Shape> FLIGHT_PARTS = List.of(
            new BossPart.Shape("snout", 1.6f, 2.0f, 0.0, 6.8, 6.6),
            new BossPart.Shape("head", 2.0f, 2.4f, 0.0, 7.2, 4.6),
            new BossPart.Shape("neck", 1.6f, 2.4f, 0.0, 5.6, 3.1),
            new BossPart.Shape("chest", 2.4f, 2.6f, 0.0, 5.0, 1.0),
            new BossPart.Shape("hips", 2.0f, 2.2f, 0.0, 5.0, -1.8),
            new BossPart.Shape("tail_base", 1.6f, 1.8f, 0.0, 3.2, -3.8)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int flightCooldown = 120;
    private int flightStateTicks;
    private int deathTicks;

    public VictorianDragon(EntityType<? extends VictorianDragon> type, Level level) {
        super(type, level);
        this.xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ATTACK_DAMAGE, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
                .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_FLIGHT_STATE, STATE_GROUNDED);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new DragonAttackGoal());
        goalSelector.addGoal(2, new DragonFlightGoal());
        goalSelector.addGoal(3, new DragonChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0f));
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
        int state = flightState();
        return state == STATE_TAKING_OFF || state == STATE_AIRBORNE ? FLIGHT_PARTS : PARTS;
    }

    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
    }

    public int flightState() {
        return entityData.get(DATA_FLIGHT_STATE);
    }

    public void setFlightState(int state) {
        entityData.set(DATA_FLIGHT_STATE, state);
        flightStateTicks = 0;
        setNoGravity(state == STATE_AIRBORNE);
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
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6.0);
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

        if (activeAttack() != ATK_NONE) {
            int atkTick = entityData.get(DATA_ATTACK_TICK);
            if (atkTick >= MAX_ATTACK_TICKS) {
                triggerAttack(ATK_NONE);
            }
        } else if (attackCooldown > 0) {
            attackCooldown--;
        }

        int state = flightState();
        if (state == STATE_GROUNDED) {
            setNoGravity(false);
            if (flightCooldown > 0) {
                flightCooldown--;
            }
        } else if (state == STATE_TAKING_OFF) {
            flightStateTicks++;
            if (flightStateTicks == 13) {
                setNoGravity(true);
                if (level() instanceof ServerLevel server) {
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2.0f, 0.7f);
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.6f, 0.65f);
                }
                setDeltaMovement(getDeltaMovement().x, 0.6, getDeltaMovement().z);
                hurtMarked = true;
            } else if (flightStateTicks > 13 && flightStateTicks < TAKEOFF_TICKS) {
                setDeltaMovement(getDeltaMovement().x * 0.9, 0.22, getDeltaMovement().z * 0.9);
            }
            if (flightStateTicks >= TAKEOFF_TICKS) {
                setFlightState(STATE_AIRBORNE);
            }
        } else if (state == STATE_AIRBORNE) {
            flightStateTicks++;
            setNoGravity(true);
            if (flightStateTicks >= MAX_AIRBORNE_TICKS && activeAttack() == ATK_NONE) {
                setFlightState(STATE_LANDING);
            }
        } else if (state == STATE_LANDING) {
            flightStateTicks++;
            setNoGravity(false);
            if (flightStateTicks == 23 && level() instanceof ServerLevel server) {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
            }
            if (flightStateTicks >= LANDING_TICKS || (flightStateTicks >= 24 && onGround())) {
                setFlightState(STATE_GROUNDED);
                flightCooldown = 140 + random.nextInt(80);
            }
        }
    }

    @Override
    protected void tickDeath() {
        setNoGravity(false);
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.ENDER_DRAGON_DEATH, 1.6f, 0.7f);
        }
        if (deathTicks == 40) {
            playSound(SoundEvents.ANVIL_LAND, 1.8f, 0.45f);
        }
        if (deathTicks >= 90 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDER_DRAGON_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<VictorianDragon> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            int flight = flightState();
            if (flight == STATE_TAKING_OFF) {
                return state.setAndContinue(TAKEOFF);
            }
            if (flight == STATE_LANDING) {
                return state.setAndContinue(LANDING);
            }
            if (flight == STATE_AIRBORNE) {
                if (getDeltaMovement().y < -0.05) {
                    return state.setAndContinue(GLIDE);
                }
                return state.setAndContinue(SOARING_FLIGHT);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(GROUNDED_IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<VictorianDragon> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_ROAR -> state.setAndContinue(ROAR);
                case ATK_BITE -> state.setAndContinue(BITE);
                case ATK_TAIL_WHIP -> state.setAndContinue(TAIL_WHIP);
                case ATK_WING_GUST -> state.setAndContinue(WING_GUST);
                case ATK_STEAM_BREATH -> state.setAndContinue(STEAM_BREATH);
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

    private class DragonFlightGoal extends Goal {
        DragonFlightGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            int state = flightState();
            if (state == STATE_AIRBORNE) {
                return getTarget() != null && activeAttack() == ATK_NONE;
            }
            if (state == STATE_GROUNDED && flightCooldown <= 0 && activeAttack() == ATK_NONE) {
                LivingEntity target = getTarget();
                return target != null && target.isAlive() && distanceTo(target) > 12.0;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return flightState() == STATE_AIRBORNE && getTarget() != null && activeAttack() == ATK_NONE;
        }

        @Override
        public void start() {
            if (flightState() == STATE_GROUNDED) {
                getNavigation().stop();
                setFlightState(STATE_TAKING_OFF);
            }
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || flightState() != STATE_AIRBORNE) {
                return;
            }
            double angle = (tickCount * 0.04) % (Math.PI * 2.0);
            double radius = 13.0;
            Vec3 desired = new Vec3(
                    target.getX() + Math.cos(angle) * radius,
                    target.getY() + 7.5 + Math.sin(tickCount * 0.06) * 1.4,
                    target.getZ() + Math.sin(angle) * radius
            );
            Vec3 toGoal = desired.subtract(position());
            Vec3 vel = toGoal.lengthSqr() > 1.0 ? toGoal.normalize().scale(0.48) : toGoal.scale(0.35);
            setDeltaMovement(getDeltaMovement().lerp(vel, 0.15));
            hurtMarked = true;
            getLookControl().setLookAt(target, 30.0f, 30.0f);
        }
    }

    private class DragonChaseGoal extends Goal {
        DragonChaseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && flightState() == STATE_GROUNDED && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0f, 30.0f);
            getNavigation().moveTo(target, 1.05);
        }
    }

    private class DragonAttackGoal extends Goal {
        private int tick;
        private int duration;

        DragonAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            int state = flightState();
            return target != null
                    && target.isAlive()
                    && attackCooldown <= 0
                    && activeAttack() == ATK_NONE
                    && (state == STATE_GROUNDED || state == STATE_AIRBORNE)
                    && distanceTo(target) <= 15.5;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE;
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 10.0 : distanceTo(target);
            int atk;
            if (flightState() == STATE_AIRBORNE) {
                if (random.nextFloat() < 0.60f) {
                    atk = ATK_STEAM_BREATH;
                    duration = 80;
                } else {
                    atk = ATK_WING_GUST;
                    duration = 40;
                }
            } else if (dist > 12.0) {
                if (random.nextFloat() < 0.65f || dist > 13.5) {
                    atk = ATK_STEAM_BREATH;
                    duration = 80;
                } else {
                    atk = ATK_WING_GUST;
                    duration = 40;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.25f && dist <= 9.0) {
                    atk = ATK_BITE;
                    duration = 28;
                } else if (roll < 0.48f && dist <= 7.0) {
                    atk = ATK_TAIL_WHIP;
                    duration = 36;
                } else if (roll < 0.68f) {
                    atk = ATK_WING_GUST;
                    duration = 40;
                } else if (roll < 0.85f || dist > 9.0) {
                    atk = ATK_STEAM_BREATH;
                    duration = 80;
                } else {
                    atk = ATK_ROAR;
                    duration = 52;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 28 + random.nextInt(24);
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
                int lock = switch (activeAttack()) {
                    case ATK_BITE -> 9;
                    case ATK_TAIL_WHIP -> 10;
                    case ATK_WING_GUST -> 16;
                    default -> duration;
                };
                if (activeAttack() == ATK_TAIL_WHIP && tick <= lock) {
                    getLookControl().setLookAt(2.0 * getX() - target.getX(), getEyeY(), 2.0 * getZ() - target.getZ(), 35.0f, 35.0f);
                } else if (tick <= lock) {
                    float turn = activeAttack() == ATK_STEAM_BREATH && tick >= 18 ? 0.25f : 35.0f;
                    getLookControl().setLookAt(target, turn, 35.0f);
                }
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            int windup = activeAttack() == ATK_WING_GUST ? 21 : activeAttack() == ATK_STEAM_BREATH ? 28 : 0;
            if (tick < windup && flightState() == STATE_AIRBORNE && target != null && distanceTo(target) > 10.0) {
                setDeltaMovement(target.position().add(0.0, 2.0, 0.0).subtract(position()).normalize().scale(0.35));
                hurtMarked = true;
            }
            switch (activeAttack()) {
                case ATK_BITE -> {
                    if (tick == 14) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.8f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2f, 0.9f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        look = look.lengthSqr() > 1e-4 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
                        Vec3 center = position().add(look.x * 5.5, 2.0, look.z * 5.5);
                        AABB box = new AABB(center, center).inflate(4.0, 3.5, 4.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, VictorianDragon.this::strikes)) {
                            e.hurt(damageSources().mobAttack(VictorianDragon.this), 20.0f);
                            e.push(look.x * 1.4, 0.4, look.z * 1.4);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_TAIL_WHIP -> {
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.65f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.0), VictorianDragon.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() > 64.0 || diff.x * look.x + diff.z * look.z >= 0.0) {
                                continue;
                            }
                            e.hurt(damageSources().mobAttack(VictorianDragon.this), 18.0f);
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.8, 0.7, push.z * 1.8);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_WING_GUST -> {
                    if (tick == 21) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2.0f, 0.65f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.8f, 0.75f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14.0), VictorianDragon.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() <= 196.0 && diff.lengthSqr() > 1e-4 && diff.normalize().dot(look) > 0.2) {
                                e.hurt(damageSources().mobAttack(VictorianDragon.this), 14.0f);
                                Vec3 push = diff.normalize();
                                e.push(push.x * 2.2, 0.7, push.z * 2.2);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_ROAR -> {
                    if (tick == 17 || tick == 30) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.2f, 0.6f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10.0), VictorianDragon.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() > 100.0) {
                                continue;
                            }
                            e.hurt(damageSources().mobAttack(VictorianDragon.this), 12.0f);
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.6, 0.45, push.z * 1.6);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_STEAM_BREATH -> {
                    if (tick == 5 || tick == 15) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.5f, 0.8f);
                    }
                    if (tick == 25) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2.0f, 0.6f);
                    }
                    if (tick >= 28 && tick <= 60 && (tick - 28) % 4 == 0) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.6f, 0.65f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16.0), VictorianDragon.this::strikes)) {
                            Vec3 diff = e.getEyePosition().subtract(getEyePosition());
                            if (diff.lengthSqr() <= 256.0 && diff.lengthSqr() > 1e-4 && diff.normalize().dot(look) > 0.55) {
                                e.hurt(damageSources().mobAttack(VictorianDragon.this), 8.0f);
                                e.igniteForSeconds(4.0f);
                            }
                        }
                    }
                    if (tick == 67) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.2f, 1.1f);
                    }
                }
            }
        }
    }
}
