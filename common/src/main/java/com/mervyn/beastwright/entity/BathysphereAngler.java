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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BathysphereAngler extends LairKeeper {

    public static final int ATK_NONE = 0;
    public static final int ATK_SNAP_LUNGE = 1;
    public static final int ATK_VORTEX_MAUL = 2;
    public static final int ATK_HYPNO_FLASH = 3;
    public static final int ATK_HULL_RAM = 4;

    private static final int SNAP_LUNGE_TICKS = 44;
    private static final int VORTEX_MAUL_TICKS = 56;
    private static final int HYPNO_FLASH_TICKS = 48;
    private static final int HULL_RAM_TICKS = 48;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(BathysphereAngler.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(BathysphereAngler.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/bathysphere_angler/boss")
    );
    private static final ResourceLocation HYPNO_RING_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "angler_hypno_ring");

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_trench_lurk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("turbine_prowl_swim");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("implosion_sink_death");
    private static final RawAnimation SNAP_LUNGE = RawAnimation.begin().thenPlay("abyssal_snap_lunge");
    private static final RawAnimation VORTEX_MAUL = RawAnimation.begin().thenPlay("vortex_maul_inhale");
    private static final RawAnimation HYPNO_FLASH = RawAnimation.begin().thenPlay("lure_hypno_flash");
    private static final RawAnimation HULL_RAM = RawAnimation.begin().thenPlay("hull_ram_charge");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("hull_front_left", 4.0f, 4.0f, 2.2, 3.8, 1.9),
            new BossPart.Shape("hull_front_right", 4.0f, 4.0f, -2.2, 3.8, 1.9),
            new BossPart.Shape("hull_rear_left", 4.0f, 4.0f, 2.2, 3.8, -1.9),
            new BossPart.Shape("hull_rear_right", 4.0f, 4.0f, -2.2, 3.8, -1.9),
            new BossPart.Shape("top_left", 4.0f, 3.0f, 2.0, 7.8, 0.0),
            new BossPart.Shape("top_right", 4.0f, 3.0f, -2.0, 7.8, 0.0),
            new BossPart.Shape("tail", 3.0f, 3.2f, 0.0, 5.4, -6.2),
            new BossPart.Shape("tail_end", 3.2f, 3.6f, 0.0, 5.2, -9.4),
            new BossPart.Shape("belly", 3.2f, 1.1f, 0.0, 2.7, -1.3),
            new BossPart.Shape("ladder", 0.6f, 4.6f, 4.0, 1.1, -3.2)
    );

    private static final BossPart.Shape DOOR = new BossPart.Shape("door", 2.0f, 6.9f, 3.9, 1.1, -3.2);
    private static final double HULL_SIDE = 4.2;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int serverAttackTicks;
    private int deathTicks;

    public BathysphereAngler(EntityType<? extends BathysphereAngler> type, Level level) {
        super(type, level);
        this.xpReward = 180;
        this.moveControl = new FlyingMoveControl(this, 16, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 340.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FLYING_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.FOLLOW_RANGE, 42.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new AnglerAttackGoal());
        goalSelector.addGoal(2, new AnglerProwlGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 18.0f));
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
        return PARTS;
    }

    @Override
    protected BossPart.Shape door() {
        return DOOR;
    }

    @Override
    protected boolean atDoor(Player player) {
        Vec3 eye = player.getEyePosition().subtract(position()).yRot(yBodyRot * Mth.DEG_TO_RAD);
        return (eye.y < DOOR.y() + DOOR.height() || eye.x > HULL_SIDE) && super.atDoor(player);
    }

    @Override
    public double exitDistance() {
        return 7.0;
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
    protected void pushEntities() {
        if (!settled()) {
            super.pushEntities();
        }
    }

    public void triggerAttack(int attack) {
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
        serverAttackTicks = 0;
    }

    public static int maxAttackDuration(int attack) {
        return switch (attack) {
            case ATK_SNAP_LUNGE -> SNAP_LUNGE_TICKS;
            case ATK_VORTEX_MAUL -> VORTEX_MAUL_TICKS;
            case ATK_HYPNO_FLASH -> HYPNO_FLASH_TICKS;
            case ATK_HULL_RAM -> HULL_RAM_TICKS;
            default -> 0;
        };
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int currentAir) {
        return currentAir;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (isEffectiveAi() && settled()) {
            sink();
        } else if (isEffectiveAi() && isInWater()) {
            moveRelative(0.06f, travelVector);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(travelVector);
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
        bossBar.setVisible(!tamed());
        int atk = activeAttack();
        if (atk != ATK_NONE) {
            serverAttackTicks++;
            int cap = maxAttackDuration(atk);
            if (cap <= 0 || serverAttackTicks > cap) {
                triggerAttack(ATK_NONE);
            }
        } else if (attackCooldown > 0) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.IRON_GOLEM_DEATH, 1.5f, 0.55f);
            playSound(SoundEvents.GLASS_BREAK, 1.4f, 0.7f);
        } else if (deathTicks == 45) {
            playSound(SoundEvents.ANVIL_LAND, 1.2f, 0.5f);
        }
        if (deathTicks >= 68 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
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
        AnimationController<BathysphereAngler> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.004) {
                return state.setAndContinue(SWIM);
            }
            return state.setAndContinue(IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<BathysphereAngler> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_SNAP_LUNGE -> state.setAndContinue(SNAP_LUNGE);
                case ATK_VORTEX_MAUL -> state.setAndContinue(VORTEX_MAUL);
                case ATK_HYPNO_FLASH -> state.setAndContinue(HYPNO_FLASH);
                case ATK_HULL_RAM -> state.setAndContinue(HULL_RAM);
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

    private void spawnHypnoRing(ServerLevel server) {
        BuiltInRegistries.ENTITY_TYPE.getOptional(HYPNO_RING_ID).ifPresent(type -> {
            Entity entity = type.create(server);
            if (entity instanceof AnglerHypnoRing ring) {
                LivingEntity target = getTarget();
                double top = getY() + 3.2;
                double y = target != null ? Mth.clamp(target.getY(0.5), getY() - 8.0, top) : top;
                Vec3 forward = Vec3.directionFromRotation(0.0f, getYRot());
                ring.moveTo(getX() + forward.x * 4.5, y, getZ() + forward.z * 4.5);
                ring.configure(this, getYRot(), 90.0f, AnglerHypnoRing.DEFAULT_DURATION);
                server.addFreshEntity(ring);
            }
        });
    }

    private class AnglerProwlGoal extends Goal {
        AnglerProwlGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            double angle = (tickCount * 0.025) % (Math.PI * 2.0);
            double radius = 9.0;
            double tx = target.getX() + Math.cos(angle) * radius;
            double ty = target.getY() + 3.0 + Math.sin(tickCount * 0.05) * 1.1;
            double tz = target.getZ() + Math.sin(angle) * radius;
            getNavigation().moveTo(tx, ty, tz, 1.0);
            getLookControl().setLookAt(target, 22.0f, 22.0f);
        }
    }

    private class AnglerAttackGoal extends Goal {
        private int tick;
        private int duration;
        private Vec3 chargeDir = Vec3.ZERO;
        private final Set<Integer> ramHitIds = new HashSet<>();

        AnglerAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE && !staying();
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            double dist = target == null ? 10.0 : distanceTo(target);
            int atk;
            if (dist <= 8.5 && random.nextFloat() < 0.42f) {
                atk = ATK_SNAP_LUNGE;
            } else if (dist <= 12.0 && random.nextFloat() < 0.40f) {
                atk = ATK_VORTEX_MAUL;
            } else if (dist >= 9.0 && random.nextFloat() < 0.50f) {
                atk = ATK_HULL_RAM;
            } else {
                atk = ATK_HYPNO_FLASH;
            }
            duration = maxAttackDuration(atk);
            tick = 0;
            chargeDir = Vec3.ZERO;
            ramHitIds.clear();
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            triggerAttack(ATK_NONE);
            attackCooldown = 36 + random.nextInt(24);
            if (tamed() && getTarget() == null) {
                setDeltaMovement(Vec3.ZERO);
            }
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
                case ATK_SNAP_LUNGE -> 17;
                case ATK_VORTEX_MAUL -> 40;
                case ATK_HULL_RAM -> 11;
                default -> duration;
            };
            if (target != null && tick <= lock) {
                getLookControl().setLookAt(target, 24.0f, 24.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_SNAP_LUNGE -> {
                    if (tick == 14) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GUARDIAN_FLOP, SoundSource.HOSTILE, 1.4f, 0.6f);
                        Vec3 dir = target != null ? target.position().subtract(position()) : getLookAngle();
                        if (dir.lengthSqr() > 0.01) {
                            setDeltaMovement(dir.normalize().scale(Mth.clamp((dir.length() - 1.5) * 0.17, 0.0, 0.75)));
                            hurtMarked = true;
                        }
                    }
                    if (tick == 22) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.5f, 0.7f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.HOSTILE, 1.3f, 0.55f);
                        Vec3 look = getLookAngle();
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5), BathysphereAngler.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() <= 72.25 && diff.normalize().dot(look) > 0.25) {
                                e.hurt(damageSources().mobAttack(BathysphereAngler.this), 14.0f);
                                Vec3 push = diff.normalize();
                                Shove.push(e, push.x * 1.1, 0.3, push.z * 1.1);
                            }
                        }
                    }
                }
                case ATK_VORTEX_MAUL -> {
                    if (tick == 13 || tick == 25 || tick == 37) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, SoundSource.HOSTILE, 1.5f, 0.75f);
                    }
                    Vec3 maw = position().add(getLookAngle().scale(3.0)).add(0.0, 2.0, 0.0);
                    if (tick >= 13 && tick <= 42 && tick % 2 == 0) {
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(15.0), BathysphereAngler.this::strikes)) {
                            Vec3 toMaw = maw.subtract(e.position());
                            double dist = toMaw.length();
                            if (dist > 1.8 && dist <= 15.0) {
                                Vec3 pull = toMaw.normalize().scale(0.30);
                                e.push(pull.x, Math.max(0.05, pull.y * 0.5), pull.z);
                                e.hurtMarked = true;
                            }
                        }
                    }
                    if (tick == 45) {
                        server.playSound(null, maw.x, maw.y, maw.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.6f, 0.6f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new AABB(maw, maw).inflate(6.0), BathysphereAngler.this::strikes)) {
                            e.hurt(damageSources().mobAttack(BathysphereAngler.this), 16.0f);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                        }
                    }
                }
                case ATK_HYPNO_FLASH -> {
                    if (tick == 14) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.3f, 1.15f);
                    }
                    if (tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.2f, 1.1f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4f, 1.25f);
                        spawnHypnoRing(server);
                    }
                }
                case ATK_HULL_RAM -> {
                    if (tick == 10) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.5f, 0.65f);
                        Vec3 dir = target != null ? target.position().add(0.0, 0.5, 0.0).subtract(position()) : getLookAngle();
                        chargeDir = dir.lengthSqr() > 0.01 ? dir.normalize() : getLookAngle();
                    }
                    if (tick >= 12 && tick <= 32 && chargeDir.lengthSqr() > 0.01) {
                        setDeltaMovement(chargeDir.scale(0.62));
                        hurtMarked = true;
                        if (tick % 2 == 0) {
                            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.0), BathysphereAngler.this::strikes)) {
                                if (ramHitIds.add(e.getId())) {
                                    server.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.4f, 0.75f);
                                    e.hurt(damageSources().mobAttack(BathysphereAngler.this), 13.0f);
                                    Shove.push(e, chargeDir.x * 1.4, 0.45, chargeDir.z * 1.4);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
