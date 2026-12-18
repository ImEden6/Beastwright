package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;

public class PneumaticWyvern extends LairMount {

    public static final int ATK_NONE = 0;
    public static final int ATK_BOLT_STRIKE = 1;
    public static final int ATK_TAIL_PILEDRIVER = 2;
    public static final int ATK_WING_GUST = 3;
    public static final int ATK_AIR_LANCE = 4;
    public static final int ATK_OVERPRESSURE_ROAR = 5;

    private static final int TAKEOFF_TICKS = 30;
    private static final int LANDING_TICKS = 28;
    private static final int MAX_AIRBORNE_TICKS = 200;
    private static final int MAX_ATTACK_TICKS = 60;
    private static final int AIR_LANCE_TICKS = 38;
    private static final Vec3 GROUND_SEAT = new Vec3(0.0, 5.4, 1.1);
    private static final Vec3 FLIGHT_SEAT = new Vec3(0.0, 6.45, 1.6);

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(PneumaticWyvern.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(PneumaticWyvern.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/pneumatic_wyvern/boss")
    );
    private static final ResourceLocation AIR_LANCE_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "pneumatic_air_lance");

    private static final RawAnimation GROUNDED_IDLE = RawAnimation.begin().thenLoop("grounded_idle");
    private static final RawAnimation PROWL = RawAnimation.begin().thenLoop("prowl");
    private static final RawAnimation TAKEOFF = RawAnimation.begin().thenPlayAndHold("takeoff");
    private static final RawAnimation SOARING_FLIGHT = RawAnimation.begin().thenLoop("soaring_flight");
    private static final RawAnimation RIDE_FLIGHT = RawAnimation.begin().thenLoop("ride_flight");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("glide");
    private static final RawAnimation LANDING = RawAnimation.begin().thenPlayAndHold("landing");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private static final RawAnimation BOLT_STRIKE = RawAnimation.begin().thenPlay("bolt_strike");
    private static final RawAnimation TAIL_PILEDRIVER = RawAnimation.begin().thenPlay("tail_piledriver");
    private static final RawAnimation WING_GUST = RawAnimation.begin().thenPlay("wing_gust");
    private static final RawAnimation AIR_LANCE = RawAnimation.begin().thenPlay("air_lance");
    private static final RawAnimation OVERPRESSURE_ROAR = RawAnimation.begin().thenPlay("overpressure_roar");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("head", 1.8f, 1.8f, 0.0, 4.2, 4.5),
            new BossPart.Shape("neck", 1.6f, 1.8f, 0.0, 3.6, 2.8),
            new BossPart.Shape("tail_base", 1.5f, 1.6f, 0.0, 1.8, -2.4),
            new BossPart.Shape("tail", 1.1f, 0.8f, 0.0, 1.8, -4.4),
            new BossPart.Shape("tail_ram", 1.1f, 1.0f, 0.0, 1.8, -6.2)
    );
    private static final List<BossPart.Shape> FLIGHT_PARTS = List.of(
            new BossPart.Shape("head", 1.8f, 1.8f, 0.0, 5.9, 4.5),
            new BossPart.Shape("neck", 1.6f, 1.8f, 0.0, 5.3, 2.8),
            new BossPart.Shape("chest", 3.0f, 2.4f, 0.0, 4.0, 0.8),
            new BossPart.Shape("hips", 2.4f, 1.8f, 0.0, 3.9, -1.0),
            new BossPart.Shape("tail_base", 1.5f, 1.6f, 0.0, 3.4, -2.8),
            new BossPart.Shape("tail_ram", 1.0f, 1.0f, 0.0, 3.5, -6.2)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int flightCooldown = 120;
    private int deathTicks;

    public PneumaticWyvern(EntityType<? extends PneumaticWyvern> type, Level level) {
        super(type, level);
        this.xpReward = 180;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 340.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FLYING_SPEED, 0.70)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WyvernAttackGoal());
        goalSelector.addGoal(2, new WyvernFlightGoal());
        goalSelector.addGoal(3, new WyvernChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        registerTargets();
        registerCompanionGoals(1.05);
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

    @Override
    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected Vec3 seat(boolean lifted) {
        return lifted ? FLIGHT_SEAT : GROUND_SEAT;
    }

    @Override
    protected void startRiderAttack() {
        triggerAttack(ATK_AIR_LANCE);
    }

    @Override
    protected void tickRiderAttack(ServerLevel server, Player rider) {
        int tick = entityData.get(DATA_ATTACK_TICK) + 1;
        if (tick >= AIR_LANCE_TICKS) {
            triggerAttack(ATK_NONE);
            return;
        }
        entityData.set(DATA_ATTACK_TICK, tick);
        tickAirLance(server, tick, riderAim(rider, PneumaticAirLance.MAX_RANGE));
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
            if (flightStateTicks == 9) {
                setNoGravity(true);
                if (level() instanceof ServerLevel server) {
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.8f, 0.75f);
                    server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.5f, 0.7f);
                }
                setDeltaMovement(getDeltaMovement().x, 0.55, getDeltaMovement().z);
                hurtMarked = !ridden();
            } else if (flightStateTicks > 9 && flightStateTicks < TAKEOFF_TICKS) {
                setDeltaMovement(getDeltaMovement().x * 0.9, 0.22, getDeltaMovement().z * 0.9);
            }
            if (flightStateTicks >= TAKEOFF_TICKS) {
                setFlightState(STATE_AIRBORNE);
            }
        } else if (state == STATE_AIRBORNE) {
            flightStateTicks++;
            setNoGravity(true);
            boolean done = ridden() ? onGround() : flightStateTicks >= MAX_AIRBORNE_TICKS || tamed() && getTarget() == null;
            if (done && activeAttack() == ATK_NONE) {
                setFlightState(STATE_LANDING);
            }
        } else if (state == STATE_LANDING) {
            flightStateTicks++;
            setNoGravity(false);
            if (flightStateTicks == 15 && level() instanceof ServerLevel server) {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.6f);
            }
            if (flightStateTicks >= LANDING_TICKS || (flightStateTicks >= 16 && onGround())) {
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
            playSound(SoundEvents.ENDER_DRAGON_DEATH, 1.4f, 0.75f);
        }
        if (deathTicks == 31) {
            playSound(SoundEvents.ANVIL_LAND, 1.6f, 0.5f);
        }
        if (deathTicks >= 60 && !level().isClientSide() && !isRemoved()) {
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
        AnimationController<PneumaticWyvern> move = new AnimationController<>(this, "move", 4, state -> {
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
                if (ridden() ? getY() - yo < -0.15 : getDeltaMovement().y < -0.05) {
                    return state.setAndContinue(GLIDE);
                }
                return state.setAndContinue(ridden() ? RIDE_FLIGHT : SOARING_FLIGHT);
            }
            if (ridden() ? walkAnimation.speed() > 0.1f : state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(PROWL);
            }
            return state.setAndContinue(GROUNDED_IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<PneumaticWyvern> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_BOLT_STRIKE -> state.setAndContinue(BOLT_STRIKE);
                case ATK_TAIL_PILEDRIVER -> state.setAndContinue(TAIL_PILEDRIVER);
                case ATK_WING_GUST -> state.setAndContinue(WING_GUST);
                case ATK_AIR_LANCE -> state.setAndContinue(AIR_LANCE);
                case ATK_OVERPRESSURE_ROAR -> state.setAndContinue(OVERPRESSURE_ROAR);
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

    private void tickAirLance(ServerLevel server, int tick, @Nullable Vec3 at) {
        if (tick == 6) {
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.3f, 1.5f);
        }
        if (tick == 11 || tick == 17 || tick == 23) {
            fireAirLance(server, at);
        }
    }

    private void fireAirLance(ServerLevel server, @Nullable Vec3 at) {
        BuiltInRegistries.ENTITY_TYPE.getOptional(AIR_LANCE_ID).ifPresent(type -> {
            if (type.create(server) instanceof PneumaticAirLance lance) {
                Vec3 origin = PneumaticAirLance.anchorFor(this);
                Vec3 aim = at != null ? at.subtract(origin) : getLookAngle();
                float yaw = (float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90.0f;
                float pitch = (float) -(Mth.atan2(aim.y, Math.sqrt(aim.x * aim.x + aim.z * aim.z)) * Mth.RAD_TO_DEG);
                lance.moveTo(origin.x, origin.y, origin.z);
                lance.configure(this, yaw, pitch, PneumaticAirLance.DEFAULT_DURATION);
                server.addFreshEntity(lance);
            }
        });
    }

    private class WyvernFlightGoal extends Goal {
        WyvernFlightGoal() {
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
                return target != null && target.isAlive() && distanceTo(target) > 10.0;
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
            double angle = (tickCount * 0.045) % (Math.PI * 2.0);
            double radius = 11.0;
            Vec3 desired = new Vec3(
                    target.getX() + Math.cos(angle) * radius,
                    target.getY() + 6.0 + Math.sin(tickCount * 0.07) * 1.2,
                    target.getZ() + Math.sin(angle) * radius
            );
            Vec3 toGoal = desired.subtract(position());
            Vec3 vel = toGoal.lengthSqr() > 1.0 ? toGoal.normalize().scale(0.45) : toGoal.scale(0.35);
            setDeltaMovement(getDeltaMovement().lerp(vel, 0.15));
            hurtMarked = true;
            getLookControl().setLookAt(target, 30.0f, 30.0f);
        }
    }

    private class WyvernChaseGoal extends Goal {
        WyvernChaseGoal() {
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

    private class WyvernAttackGoal extends Goal {
        private int tick;
        private int duration;

        WyvernAttackGoal() {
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
                    && distanceTo(target) <= 26.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE && !staying();
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 10.0 : distanceTo(target);
            int atk;
            if (flightState() == STATE_AIRBORNE) {
                if (random.nextFloat() < 0.65f || dist > 15.0) {
                    atk = ATK_AIR_LANCE;
                    duration = AIR_LANCE_TICKS;
                } else {
                    atk = ATK_WING_GUST;
                    duration = 32;
                }
            } else if (dist > 11.0) {
                if (random.nextFloat() < 0.65f || dist > 11.5) {
                    atk = ATK_AIR_LANCE;
                    duration = AIR_LANCE_TICKS;
                } else {
                    atk = ATK_WING_GUST;
                    duration = 32;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.26f && dist <= 8.0) {
                    atk = ATK_BOLT_STRIKE;
                    duration = 24;
                } else if (roll < 0.50f && dist <= 9.0) {
                    atk = ATK_TAIL_PILEDRIVER;
                    duration = 36;
                } else if (roll < 0.72f) {
                    atk = ATK_WING_GUST;
                    duration = 32;
                } else if (roll < 0.88f) {
                    atk = ATK_AIR_LANCE;
                    duration = AIR_LANCE_TICKS;
                } else {
                    atk = ATK_OVERPRESSURE_ROAR;
                    duration = 52;
                }
            }
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 28 + random.nextInt(22);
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
                case ATK_BOLT_STRIKE -> 5;
                case ATK_WING_GUST -> 11;
                default -> duration;
            };
            if (target != null && tick <= lock) {
                getLookControl().setLookAt(target, 35.0f, 35.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            if (activeAttack() == ATK_WING_GUST && tick < 16 && flightState() == STATE_AIRBORNE && target != null && distanceTo(target) > 9.0) {
                setDeltaMovement(target.position().add(0.0, 2.0, 0.0).subtract(position()).normalize().scale(0.35));
                hurtMarked = true;
            }
            switch (activeAttack()) {
                case ATK_BOLT_STRIKE -> {
                    if (tick == 10) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 1.8f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2f, 1.1f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        look = look.lengthSqr() > 1e-4 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
                        Vec3 center = position().add(look.x * 4.5, 1.5, look.z * 4.5);
                        AABB box = new AABB(center, center).inflate(3.5, 3.0, 3.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, PneumaticWyvern.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PneumaticWyvern.this), 16.0f);
                            e.push(look.x * 1.3, 0.35, look.z * 1.3);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_TAIL_PILEDRIVER -> {
                    if (tick == 18) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.65f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5), PneumaticWyvern.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PneumaticWyvern.this), 18.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.5, 0.65, push.z * 1.5);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_WING_GUST -> {
                    if (tick == 16) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.8f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.6f, 0.8f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12.0), PneumaticWyvern.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() <= 144.0 && diff.lengthSqr() > 1e-4 && diff.normalize().dot(look) > 0.2) {
                                e.hurt(damageSources().mobAttack(PneumaticWyvern.this), 11.0f);
                                Vec3 push = diff.normalize();
                                e.push(push.x * 2.0, 0.6, push.z * 2.0);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_AIR_LANCE -> tickAirLance(server, tick, target == null ? null : target.getEyePosition());
                case ATK_OVERPRESSURE_ROAR -> {
                    if (tick == 19 || tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.0f, 0.65f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.3f, 0.75f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(11.0), PneumaticWyvern.this::strikes)) {
                            e.hurt(damageSources().mobAttack(PneumaticWyvern.this), 9.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.4, 0.4, push.z * 1.4);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }
}
