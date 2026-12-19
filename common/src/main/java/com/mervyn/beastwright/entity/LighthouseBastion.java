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
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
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
import software.bernie.geckolib.animation.keyframe.event.ParticleKeyframeEvent;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class LighthouseBastion extends LairKeeper {

    public static final int ATK_NONE = 0;
    public static final int ATK_QUAKE_STOMP = 1;
    public static final int ATK_SNAP_LUNGE = 2;
    public static final int ATK_SOLAR_SWEEP = 3;
    public static final int ATK_FORTIFY = 4;

    private static final float TURN = 5.0f;
    private static final int WALK_BLEND = 4;
    private static final int ACTION_BLEND = 2;
    private static final List<String> FEET = List.of("foot_bl", "foot_fl", "foot_br", "foot_fr");
    private static final Set<String> BLOWS = Set.of("quake_shockwave", "jaw_snap_burst", "spire_beacon_pulse", "spire_spark_burst");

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
            new BossPart.Shape("hull_fl", 3.4f, 3.45f, 0.98, 2.53, 1.69),
            new BossPart.Shape("hull_fr", 3.4f, 3.45f, -0.98, 2.53, 1.69),
            new BossPart.Shape("hull_ml", 3.4f, 3.45f, 0.98, 2.53, 0.0),
            new BossPart.Shape("hull_mr", 3.4f, 3.45f, -0.98, 2.53, 0.0),
            new BossPart.Shape("hull_bl", 3.4f, 3.45f, 0.98, 2.53, -1.69),
            new BossPart.Shape("hull_br", 3.4f, 3.45f, -0.98, 2.53, -1.69),
            new BossPart.Shape("corner_fl", 1.4f, 2.89f, 2.39, 3.09, 3.1),
            new BossPart.Shape("corner_fr", 1.4f, 2.89f, -2.39, 3.09, 3.1),
            new BossPart.Shape("corner_bl", 1.4f, 2.89f, 2.39, 3.09, -3.1),
            new BossPart.Shape("corner_br", 1.4f, 2.89f, -2.39, 3.09, -3.1),
            new BossPart.Shape("tower", 2.8f, 3.22f, 0.0, 5.98, -0.56),
            new BossPart.Shape("tower_top", 2.5f, 3.16f, 0.0, 9.2, -0.56),
            new BossPart.Shape("gallery", 3.0f, 1.46f, 0.0, 12.36, -0.56),
            new BossPart.Shape("lantern", 2.3f, 2.34f, 0.0, 13.82, -0.56),
            new BossPart.Shape("porch", 1.2f, 2.5f, 1.8, 5.98, -0.56),
            new BossPart.Shape("neck", 1.8f, 1.38f, 0.0, 2.76, 4.1),
            new BossPart.Shape("head", 2.8f, 2.37f, 0.0, 2.32, 6.1),
            new BossPart.Shape("tail_1", 2.4f, 1.65f, 0.0, 2.67, -4.5),
            new BossPart.Shape("tail_2", 1.7f, 1.13f, 0.0, 2.69, -6.1),
            new BossPart.Shape("leg_fl", 2.5f, 2.5f, 4.6, 0.0, 5.1),
            new BossPart.Shape("leg_fr", 2.5f, 2.5f, -4.6, 0.0, 5.1),
            new BossPart.Shape("leg_bl", 2.5f, 2.5f, 4.6, 0.0, -5.1),
            new BossPart.Shape("leg_br", 2.5f, 2.5f, -4.6, 0.0, -5.1),
            new BossPart.Shape("leg_fl_top", 2.4f, 2.5f, 4.0, 2.5, 4.4),
            new BossPart.Shape("leg_fr_top", 2.4f, 2.5f, -4.0, 2.5, 4.4),
            new BossPart.Shape("leg_bl_top", 2.4f, 2.5f, 4.0, 2.5, -4.4),
            new BossPart.Shape("leg_br_top", 2.4f, 2.5f, -4.0, 2.5, -4.4),
            new BossPart.Shape("ladder", 0.7f, 4.0f, 3.22, 0.91, 0.0),
            new BossPart.Shape("anchor", 1.6f, 2.63f, -4.43, 4.47, 0.84)
    );

    private static final BossPart.Shape DOOR = new BossPart.Shape("door", 2.0f, 7.4f, 2.7, 0.8, -0.3);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private record Effect(String name, String locator, Supplier<Vec3> aim, int due) {
    }

    private final List<Effect> effects = new ArrayList<>();
    private int renderedAt;
    private int steppedAt;
    private int struckAt;
    private int nextFoot;
    private int attackCooldown = 30;
    private int deathTicks;

    public LighthouseBastion(EntityType<? extends LighthouseBastion> type, Level level) {
        super(type, level);
        this.xpReward = 160;
        this.moveControl = new MoveControl(this) {
            @Override
            protected float rotlerp(float from, float to, float max) {
                return super.rotlerp(from, to, TURN);
            }
        };
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.STEP_HEIGHT, 2.0);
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
        registerTargets();
        registerCompanionGoals(1.0, 18.0, 11.0);
    }

    @Override
    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    @Override
    protected List<BossPart.Shape> parts() {
        return PARTS;
    }

    @Override
    protected BossPart.Shape door() {
        return DOOR;
    }

    @Override
    protected float footprint() {
        return 4.7f;
    }

    // Only walls and floors meet the entity box, everything else goes through the parts
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean partsPickable() {
        return super.isPickable();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean partsSolid() {
        return settled();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isInWall() {
        return !settled() && super.isInWall();
    }

    @Override
    protected double strikeCeiling() {
        return getY() + 4.6;
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        float step = super.tickHeadTurn(yRot, animStep);
        if (!settled()) {
            setYRot(Mth.approachDegrees(yRotO, getYRot(), TURN));
            yBodyRot = Mth.approachDegrees(yBodyRotO, yBodyRot, TURN);
            yHeadRot = Mth.approachDegrees(yHeadRotO, yHeadRot, TURN);
        }
        return step;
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
        return getBoundingBox().inflate(6.0, 8.0, 6.0);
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
        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    public void tick() {
        super.tick();
        blocksBuilding = !settled();
        if (level().isClientSide) {
            effects.removeIf(effect -> {
                if (effect.due() >= tickCount) {
                    return false;
                }
                play(effect.name(), effect.locator(), effect.aim());
                return true;
            });
            if (unrendered()) {
                playUnrendered();
            }
        }
    }

    public boolean unrendered() {
        return tickCount - renderedAt > 3;
    }

    public Vec3 soundSpot(String locator) {
        if (!locator.startsWith("foot_")) {
            return position();
        }
        Vec3 foot = new Vec3(locator.endsWith("l") ? 4.7 : -4.7, 0.0, locator.charAt(5) == 'f' ? 5.22 : -5.22);
        return foot.yRot(-yBodyRot * Mth.DEG_TO_RAD).add(position());
    }

    // GeckoLib only runs keyframes while the boss is on screen, so steps and blows behind the player come from here
    private void playUnrendered() {
        int tick = entityData.get(DATA_ATTACK_TICK);
        if (isDeadOrDying()) {
            playAt(deathTicks, 54, "spire_spark_burst", "spire_tip");
        } else if (activeAttack() == ATK_QUAKE_STOMP) {
            playAt(tick, 36, "quake_shockwave", "foot_fr");
        } else if (activeAttack() == ATK_SNAP_LUNGE) {
            playAt(tick, 32, "jaw_snap_burst", "jaw_bite");
        } else if (activeAttack() == ATK_FORTIFY) {
            playAt(tick, 26, "spire_beacon_pulse", "spire_tip");
        } else if (activeAttack() == ATK_NONE && tickCount - steppedAt >= 16 && Math.hypot(getX() - xo, getZ() - zo) > 0.02) {
            play("bastion_footfall", FEET.get(nextFoot), () -> null);
        }
    }

    private void playAt(int now, int hit, String effect, String locator) {
        if (now >= hit && now < hit + 4) {
            play(effect, locator, () -> null);
        }
    }

    private void queue(ParticleKeyframeEvent<LighthouseBastion> event, int blend, Supplier<Vec3> aim) {
        String effect = event.getKeyframeData().getEffect();
        // GeckoLib fires keyframes early by the controller's blend time
        int wait = (int) Math.round(event.getKeyframeData().getStartTick() + blend - event.getAnimationTick());
        if (wait >= -4 || !effect.equals("bastion_footfall") && !BLOWS.contains(effect)) {
            effects.add(new Effect(effect, event.getKeyframeData().getLocator(), aim, tickCount + Math.max(0, wait)));
        }
    }

    private void play(String effect, String locator, Supplier<Vec3> aim) {
        if (effect.equals("bastion_footfall")) {
            if (tickCount - steppedAt < 8) {
                return;
            }
            steppedAt = tickCount;
            nextFoot = (FEET.indexOf(locator) + 1) % FEET.size();
        } else if (BLOWS.contains(effect)) {
            if (tickCount - struckAt < 8) {
                return;
            }
            struckAt = tickCount;
        }
        ClientFxBridge.onParticleKeyframe(this, effect, locator, aim);
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 1.5f, 0.6f);
        }
        if (deathTicks == 54) {
            playSound(SoundEvents.ANVIL_LAND, 1.5f, 0.5f);
        }
        if (deathTicks >= 104 && !level().isClientSide() && !isRemoved()) {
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
        AnimationController<LighthouseBastion> move = new AnimationController<>(this, "move", WALK_BLEND, state -> {
            renderedAt = tickCount;
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(IDLE);
        });
        move.setParticleKeyframeHandler(e -> queue(e, WALK_BLEND, () -> null));
        controllers.add(move);

        AnimationController<LighthouseBastion> action = new AnimationController<>(this, "action", ACTION_BLEND, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_QUAKE_STOMP -> state.setAndContinue(QUAKE_STOMP);
                case ATK_SNAP_LUNGE -> state.setAndContinue(SNAP_LUNGE);
                case ATK_SOLAR_SWEEP -> state.setAndContinue(SOLAR_SWEEP);
                case ATK_FORTIFY -> state.setAndContinue(FORTIFY);
                default -> rest(state);
            };
        });
        action.setParticleKeyframeHandler(e -> {
            float baseYaw = getYRot();
            queue(e, ACTION_BLEND, e.getKeyframeData().getEffect().equals("solar_beam_burst") ? () -> {
                Vec3 dir = sweepDirection(baseYaw, Mth.clamp(entityData.get(DATA_ATTACK_TICK), 28, 60));
                return new Vec3(dir.x, -0.72, dir.z).normalize();
            } : () -> null);
        });
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private static Vec3 sweepDirection(float baseYaw, int tick) {
        float rad = (baseYaw + Mth.lerp((tick - 28) / 32.0f, -55.0f, 55.0f)) * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
    }

    private List<LivingEntity> within(ServerLevel server, double reach, double up) {
        AABB box = new AABB(getX() - reach, getY() - 6.0, getZ() - reach, getX() + reach, getY() + up, getZ() + reach);
        return server.getEntitiesOfClass(LivingEntity.class, box, e -> strikes(e) && e.position().subtract(position()).horizontalDistance() <= reach);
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
            if (target.position().subtract(position()).horizontalDistance() > 7.0) {
                getNavigation().moveTo(target, 1.0);
            } else {
                getNavigation().stop();
            }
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
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 26.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE && !staying();
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            int atk;
            if (dist > 15.0) {
                if (random.nextFloat() < 0.6f) {
                    atk = ATK_SOLAR_SWEEP;
                    duration = 80;
                } else {
                    atk = ATK_SNAP_LUNGE;
                    duration = 60;
                }
            } else {
                float roll = random.nextFloat();
                if (roll < 0.30f) {
                    atk = ATK_QUAKE_STOMP;
                    duration = 68;
                } else if (roll < 0.58f) {
                    atk = ATK_SNAP_LUNGE;
                    duration = 60;
                } else if (roll < 0.80f) {
                    atk = ATK_SOLAR_SWEEP;
                    duration = 80;
                } else {
                    atk = ATK_FORTIFY;
                    duration = 72;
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
            if (target != null && tick < (activeAttack() == ATK_SOLAR_SWEEP ? 27 : 22)) {
                getLookControl().setLookAt(target, 30.0f, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_QUAKE_STOMP -> {
                    if (tick == 36) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.8f, 0.5f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, 0.6f);
                        for (LivingEntity e : within(server, 13.0, 4.0)) {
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
                    if (tick == 22) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3f, 0.7f);
                        Vec3 toTarget = target != null
                                ? new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ())
                                : new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        double dist = toTarget.length();
                        Vec3 dir = dist > 1e-4 ? toTarget.scale(1.0 / dist) : new Vec3(0.0, 0.0, 1.0);
                        double speed = Mth.clamp((dist - 6.5) * 0.23, 0.2, 1.8);
                        setDeltaMovement(dir.x * speed, 0.25, dir.z * speed);
                        hurtMarked = true;
                    }
                    if (tick == 32) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.6f, 0.65f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        Vec3 center = position().add(look.x * 6.5, 0.0, look.z * 6.5);
                        AABB box = new AABB(center.x - 3.5, getY(), center.z - 3.5, center.x + 3.5, getY() + 5.0, center.z + 3.5);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, LighthouseBastion.this::strikes)) {
                            e.hurt(damageSources().mobAttack(LighthouseBastion.this), 15.0f);
                            e.push(look.x * 1.2, 0.4, look.z * 1.2);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_SOLAR_SWEEP -> {
                    if (tick == 27) {
                        sweepBaseYaw = getYRot();
                    }
                    if (tick == 28) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8f, 0.85f);
                    }
                    if (tick >= 28 && tick <= 60 && (tick - 28) % 3 == 0) {
                        Vec3 beamDir = sweepDirection(sweepBaseYaw, tick);
                        for (LivingEntity e : within(server, 22.0, 14.0)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr < 1e-4 || diff.normalize().dot(beamDir) > 0.92) {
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
                    if (tick == 26) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.8f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 0.75f);
                        for (LivingEntity e : within(server, 12.0, 12.0)) {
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
