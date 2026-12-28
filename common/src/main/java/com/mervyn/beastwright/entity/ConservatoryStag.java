package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.registry.BWSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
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
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ConservatoryStag extends LairKeeper {

    public static final int ATK_NONE = 0;
    public static final int ATK_ANTLER_CHARGE = 1;
    public static final int ATK_HOOF_SLAM = 2;
    public static final int ATK_ANTLER_CLEAVE = 3;
    public static final int ATK_SOLAR_BEAM = 4;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_SHIFTS_UNTIL = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> DATA_OPEN_UNTIL = SynchedEntityData.defineId(ConservatoryStag.class, EntityDataSerializers.LONG);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "lair/conservatory_stag/boss")
    );

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation LIE_DOWN = RawAnimation.begin().thenPlay("lie_down").thenLoop("resting");
    private static final RawAnimation RESTING = RawAnimation.begin().thenLoop("resting");
    private static final RawAnimation GET_UP = RawAnimation.begin().thenPlay("get_up").thenLoop("idle");
    private static final RawAnimation FLANK_OPEN = RawAnimation.begin().thenPlay("flank_open");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("trot_walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("greenhouse_shatter_death");
    private static final RawAnimation ANTLER_CHARGE = RawAnimation.begin().thenLoop("antler_charge");
    private static final RawAnimation HOOF_SLAM = RawAnimation.begin().thenPlay("hoof_rearing_slam");
    private static final RawAnimation ANTLER_CLEAVE = RawAnimation.begin().thenPlay("antler_sweep_cleave");
    private static final RawAnimation SOLAR_BEAM = RawAnimation.begin().thenPlay("solarium_bloom_beam");
    private static final Gait GAIT = new Gait(BWSounds.CONSERVATORY_STAG_STEP, 28, 14, 27);
    private static final float WALK_SPEED = 1.5f;

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("head", 2.2f, 1.8f, 0.0, 9.6, 4.8),
            new BossPart.Shape("neck", 1.8f, 3.2f, 0.0, 6.6, 3.2),
            new BossPart.Shape("chest", 3.0f, 3.6f, 0.0, 4.1, 1.5),
            new BossPart.Shape("rump", 3.0f, 3.5f, 0.0, 4.1, -1.3)
    );

    private static final List<BossPart.Shape> LYING_PARTS = List.of(
            new BossPart.Shape("head", 2.2f, 1.8f, 0.0, 5.4, 4.5),
            new BossPart.Shape("neck", 1.8f, 3.3f, 0.0, 2.4, 3.2),
            new BossPart.Shape("chest", 3.0f, 3.6f, 0.0, 0.0, 1.5),
            new BossPart.Shape("rump", 3.0f, 3.5f, 0.0, 0.0, -1.3),
            new BossPart.Shape("forelegs", 3.0f, 1.6f, 0.0, 0.0, 4.0),
            new BossPart.Shape("haunch_left", 1.8f, 2.2f, 1.9, 0.0, -1.2),
            new BossPart.Shape("haunch_right", 1.8f, 2.2f, -1.9, 0.0, -1.2)
    );
    private static final float LYING_HEIGHT = 3.7f;

    private static final BossPart.Shape LEFT_FLANK = new BossPart.Shape("door", 2.4f, 4.4f, 1.3, 2.8, 0.4);
    private static final BossPart.Shape RIGHT_FLANK = new BossPart.Shape("door", 2.4f, 4.4f, -1.3, 2.8, 0.4);
    private static final BossPart.Shape LYING_LEFT_FLANK = new BossPart.Shape("door", 2.4f, 3.4f, 1.3, 0.2, 0.4);
    private static final BossPart.Shape LYING_RIGHT_FLANK = new BossPart.Shape("door", 2.4f, 3.4f, -1.3, 0.2, 0.4);

    private static final Vec3 LOOKOUT = new Vec3(0.0, 8.2, -0.8);
    private static final double LYING_DROP = 4.1;

    private static final int LIE_DOWN_TICKS = 40;
    private static final int BELLY_LANDS = MOVE_BLEND + 30;
    private static final int GET_UP_TICKS = 36;
    private static final int FLANK_TICKS = 48;
    private static final int FLANK_OPENS = 20;
    private static final double VISITOR_RANGE = 12.0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private int attackCooldown = 30;
    private int deathTicks = -MOVE_BLEND;
    private boolean knockedRight;
    private final Set<UUID> visitors = new HashSet<>();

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
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_SHIFTS_UNTIL, 0L);
        builder.define(DATA_OPEN_UNTIL, 0L);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new StagAttackGoal());
        goalSelector.addGoal(2, new StagChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        registerTargets();
        registerCompanionGoals(1.0);
    }

    @Override
    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    @Override
    protected List<BossPart.Shape> parts() {
        return settled() ? LYING_PARTS : PARTS;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions standing = super.getDefaultDimensions(pose);
        return settled() ? EntityDimensions.scalable(standing.width(), LYING_HEIGHT) : standing;
    }

    @Override
    protected BossPart.Shape door() {
        if (staying()) {
            return knockedRight ? LYING_RIGHT_FLANK : LYING_LEFT_FLANK;
        }
        return knockedRight ? RIGHT_FLANK : LEFT_FLANK;
    }

    @Override
    public Vec3 lookout() {
        return settled() ? LOOKOUT.subtract(0.0, LYING_DROP, 0.0) : LOOKOUT;
    }

    @Override
    protected boolean atDoor(Player player) {
        knockedRight = Vec3.directionFromRotation(0.0f, yBodyRot + 90.0f).dot(player.position().subtract(position())) > 0.0;
        return super.atDoor(player);
    }

    @Override
    public void setStaying(boolean staying) {
        if (staying != staying() && getOwnerUUID() != null) {
            entityData.set(DATA_SHIFTS_UNTIL, level().getGameTime() + (staying ? LIE_DOWN_TICKS : GET_UP_TICKS));
        }
        super.setStaying(staying);
    }

    private boolean shifting() {
        return level().getGameTime() < entityData.get(DATA_SHIFTS_UNTIL);
    }

    public boolean flanksOpen() {
        return level().getGameTime() < entityData.get(DATA_OPEN_UNTIL);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || shifting() || flanksOpen();
    }

    @Override
    protected void letIn(ServerPlayer visitor) {
        if (activeAttack() != ATK_NONE) {
            super.letIn(visitor);
            return;
        }
        if (!Interiors.welcomes(visitor, this)) {
            return;
        }
        visitors.add(visitor.getUUID());
        if (!flanksOpen()) {
            entityData.set(DATA_OPEN_UNTIL, level().getGameTime() + FLANK_TICKS);
            playSound(SoundEvents.IRON_DOOR_OPEN, 1.0f, 0.7f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || isRemoved()) {
            return;
        }
        long now = server.getGameTime();
        if (settled() && now == entityData.get(DATA_SHIFTS_UNTIL) - LIE_DOWN_TICKS + BELLY_LANDS) {
            playSound(BWSounds.CONSERVATORY_STAG_HOOF_SLAM.get(), 0.5f, 0.8f);
        }
        if (!visitors.isEmpty() && now >= entityData.get(DATA_OPEN_UNTIL) - FLANK_TICKS + FLANK_OPENS) {
            for (UUID id : visitors) {
                if (server.getPlayerByUUID(id) instanceof ServerPlayer visitor && visitor.isAlive() && visitor.closerThan(this, VISITOR_RANGE)) {
                    super.letIn(visitor);
                }
            }
            visitors.clear();
        }
    }

    // The core reaches the ground but the body starts 4 blocks up when it stands, so only the parts are solid
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean partsSolid() {
        return settled();
    }

    @Override
    protected void pushEntities() {
        if (!settled()) {
            super.pushEntities();
        }
    }

    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, -ACTION_BLEND);
    }

    @Override
    public ResourceKey<LootTable> getDefaultLootTable() {
        return BOSS_LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(12.0);
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.GREEN;
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 38) {
            playSound(BWSounds.CONSERVATORY_STAG_COLLAPSE.get(), 1.8f, 1.0f);
        }
        if (deathTicks >= 76 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return BWSounds.CONSERVATORY_STAG_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BWSounds.CONSERVATORY_STAG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BWSounds.CONSERVATORY_STAG_DEATH.get();
    }

    @Override
    protected Gait gait() {
        return GAIT;
    }

    @Override
    protected float walkSpeed() {
        return WALK_SPEED;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        WalkController<ConservatoryStag> move = new WalkController<>(List.of(WALK), state -> {
            state.setControllerSpeed(1.0f);
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (settled()) {
                return state.setAndContinue(shifting() || state.isCurrentAnimation(LIE_DOWN) ? LIE_DOWN : RESTING);
            }
            if (shifting()) {
                return state.setAndContinue(GET_UP);
            }
            if (moving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                state.setControllerSpeed(WALK_SPEED);
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(state.isCurrentAnimation(GET_UP) ? GET_UP : IDLE);
        });
        move.setParticleKeyframeHandler(this::puff);
        controllers.add(move);

        AnimationController<ConservatoryStag> action = new AnimationController<>("action", ACTION_BLEND, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_ANTLER_CHARGE -> state.setAndContinue(ANTLER_CHARGE);
                case ATK_HOOF_SLAM -> state.setAndContinue(HOOF_SLAM);
                case ATK_ANTLER_CLEAVE -> state.setAndContinue(ANTLER_CLEAVE);
                case ATK_SOLAR_BEAM -> state.setAndContinue(SOLAR_BEAM);
                default -> rest(state);
            };
        });
        action.setParticleKeyframeHandler(this::puffAttack);
        controllers.add(action);

        controllers.add(new AnimationController<>("flanks", 0,
                state -> flanksOpen() && !isDeadOrDying() ? state.setAndContinue(FLANK_OPEN) : rest(state)));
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
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 24.0;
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
            if (dist > 11.0) {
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
            tick = -ACTION_BLEND;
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
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_CHARGE.get(), SoundSource.HOSTILE, 1.3f, 1.0f);
                    }
                    if (tick >= 5 && tick <= 34) {
                        if (tick % 8 == 0) {
                            server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_GALLOP.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
                        }
                        setYRot((float) (Mth.atan2(chargeDir.z, chargeDir.x) * (180.0 / Math.PI)) - 90.0f);
                        yBodyRot = getYRot();
                        setYHeadRot(getYRot());
                        setDeltaMovement(chargeDir.x * 0.92, getDeltaMovement().y, chargeDir.z * 0.92);
                        hurtMarked = true;
                        AABB trampleBox = getBoundingBox().inflate(2.6, 0.8, 2.6).move(chargeDir.x * 2.2, 0.0, chargeDir.z * 2.2);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, trampleBox, ConservatoryStag.this::strikes)) {
                            if (chargeHits.add(e.getId())) {
                                e.hurtServer(server, damageSources().mobAttack(ConservatoryStag.this), 15.0f);
                                e.push(chargeDir.x * 1.6, 0.55, chargeDir.z * 1.6);
                                e.hurtMarked = true;
                                server.playSound(null, e.getX(), e.getY(), e.getZ(), BWSounds.CONSERVATORY_STAG_GORE.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
                            }
                        }
                    }
                }
                case ATK_HOOF_SLAM -> {
                    if (tick == 40) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_HOOF_SLAM.get(), SoundSource.HOSTILE, 1.6f, 1.0f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        Vec3 fwd = look.lengthSqr() > 1e-4 ? look.normalize() : new Vec3(0.0, 0.0, 1.0);
                        Vec3 center = position().add(fwd.x * 3.6, 0.0, fwd.z * 3.6);
                        AABB box = new AABB(center, center).inflate(8.0, 3.5, 8.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, ConservatoryStag.this::strikes)) {
                            e.hurtServer(server, damageSources().mobAttack(ConservatoryStag.this), 16.0f);
                            Vec3 diff = e.position().subtract(center);
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : fwd;
                            e.push(push.x * 1.45, 0.6, push.z * 1.45);
                            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_ANTLER_CLEAVE -> {
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_ANTLER_CLEAVE.get(), SoundSource.HOSTILE, 1.6f, 1.0f);
                        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
                        if (look.lengthSqr() < 1e-4) {
                            look = new Vec3(0.0, 0.0, 1.0);
                        } else {
                            look = look.normalize();
                        }
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5), ConservatoryStag.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= 100.0 && (distSqr < 1e-4 || diff.normalize().dot(look) > -0.2)) {
                                e.hurtServer(server, damageSources().mobAttack(ConservatoryStag.this), 14.0f);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * 1.4, 0.4, push.z * 1.4);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
                case ATK_SOLAR_BEAM -> {
                    if (tick == 20) {
                        server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_SOLAR_BEAM.get(), SoundSource.HOSTILE, 1.8f, 1.0f);
                    }
                    if (tick >= 20 && tick <= 56 && tick % 4 == 0) {
                        if (tick % 12 == 0) {
                            server.playSound(null, getX(), getY(), getZ(), BWSounds.CONSERVATORY_STAG_BEAM_HUM.get(), SoundSource.HOSTILE, 1.4f, 1.0f);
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
                                e.hurtServer(server, damageSources().mobAttack(ConservatoryStag.this), 5.0f);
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
