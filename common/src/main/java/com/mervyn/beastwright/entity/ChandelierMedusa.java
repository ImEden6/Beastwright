package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import java.util.List;

public class ChandelierMedusa extends LairKeeper {

    public static final int ATK_NONE = 0;
    public static final int ATK_WHIP_LASH = 1;
    public static final int ATK_PRISM_CAGE = 2;
    public static final int ATK_NOVA_FLARE = 3;
    public static final int ATK_VORTEX_PULL = 4;

    private static final int WHIP_LASH_TICKS = 44;
    private static final int PRISM_CAGE_TICKS = 56;
    private static final int NOVA_FLARE_TICKS = 52;
    private static final int VORTEX_PULL_TICKS = 48;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(ChandelierMedusa.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(ChandelierMedusa.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/chandelier_medusa/boss")
    );
    private static final ResourceLocation NOVA_RING_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "medusa_nova_ring");

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle_abyssal_drift");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("bell_pulse_swim");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("shattered_chandelier_death");
    private static final RawAnimation WHIP_LASH = RawAnimation.begin().thenPlay("filament_whip_lash");
    private static final RawAnimation PRISM_CAGE = RawAnimation.begin().thenPlay("prism_cage_descend");
    private static final RawAnimation NOVA_FLARE = RawAnimation.begin().thenPlay("chandelier_nova_flare");
    private static final RawAnimation VORTEX_PULL = RawAnimation.begin().thenPlay("vortex_reel_pull");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("bell", 4.0f, 3.0f, 0.0, 5.7, 0.0),
            new BossPart.Shape("dome", 2.2f, 3.0f, 0.0, 8.7, 0.0),
            new BossPart.Shape("ladder", 0.6f, 5.9f, -1.28, 1.2, -3.1),
            new BossPart.Shape("porch", 1.2f, 2.4f, -1.05, 6.9, -2.6)
    );

    private static final BossPart.Shape DOOR = new BossPart.Shape("door", 1.0f, 6.9f, -1.25, 1.2, -3.05);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int serverAttackTicks;
    private int deathTicks;

    public ChandelierMedusa(EntityType<? extends ChandelierMedusa> type, Level level) {
        super(type, level);
        this.xpReward = 150;
        this.moveControl = new FlyingMoveControl(this, 16, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 280.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FLYING_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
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
        goalSelector.addGoal(1, new MedusaAttackGoal());
        goalSelector.addGoal(2, new MedusaDriftGoal());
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
        return PARTS;
    }

    @Override
    protected BossPart.Shape door() {
        return DOOR;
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
            case ATK_WHIP_LASH -> WHIP_LASH_TICKS;
            case ATK_PRISM_CAGE -> PRISM_CAGE_TICKS;
            case ATK_NOVA_FLARE -> NOVA_FLARE_TICKS;
            case ATK_VORTEX_PULL -> VORTEX_PULL_TICKS;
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
            moveRelative(0.08f, travelVector);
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
    public void tick() {
        super.tick();
        int attackTick = entityData.get(DATA_ATTACK_TICK);
        if (!level().isClientSide || !isAlive() || activeAttack() != ATK_VORTEX_PULL || attackTick < 12 || attackTick > 34) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = 4.0 + random.nextDouble() * 7.0;
            double x = getX() + Math.cos(angle) * radius;
            double y = getY() - 4.0 + random.nextDouble() * 7.0;
            double z = getZ() + Math.sin(angle) * radius;
            level().addParticle(ParticleTypes.SCRAPE, x, y, z, (getX() - x) * 6.0, (getY() + 2.0 - y) * 6.0, (getZ() - z) * 6.0);
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            playSound(SoundEvents.GLASS_BREAK, 1.6f, 0.65f);
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 0.7f);
        }
        if (deathTicks >= 68 && !level().isClientSide() && !isRemoved()) {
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
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ChandelierMedusa> move = new AnimationController<>(this, "move", 4, state -> {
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

        AnimationController<ChandelierMedusa> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_WHIP_LASH -> state.setAndContinue(WHIP_LASH);
                case ATK_PRISM_CAGE -> state.setAndContinue(PRISM_CAGE);
                case ATK_NOVA_FLARE -> state.setAndContinue(NOVA_FLARE);
                case ATK_VORTEX_PULL -> state.setAndContinue(VORTEX_PULL);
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

    private void spawnNovaRing(ServerLevel server) {
        BuiltInRegistries.ENTITY_TYPE.getOptional(NOVA_RING_ID).ifPresent(type -> {
            Entity entity = type.create(server);
            if (entity instanceof MedusaNovaRing ring) {
                LivingEntity target = getTarget();
                double top = getY() + 3.0;
                double y = target != null ? Mth.clamp(target.getY(0.5), getY() - 8.0, top) : top;
                ring.moveTo(getX(), y, getZ());
                ring.configure(this, MedusaNovaRing.DEFAULT_DURATION);
                server.addFreshEntity(ring);
            }
        });
    }

    private class MedusaDriftGoal extends Goal {
        MedusaDriftGoal() {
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
            double angle = (tickCount * 0.03) % (Math.PI * 2.0);
            double radius = 8.0;
            double tx = target.getX() + Math.cos(angle) * radius;
            double ty = target.getY() + 4.5 + Math.sin(tickCount * 0.06) * 0.9;
            double tz = target.getZ() + Math.sin(angle) * radius;
            getNavigation().moveTo(tx, ty, tz, 1.0);
            getLookControl().setLookAt(target, 25.0f, 25.0f);
        }
    }

    private class MedusaAttackGoal extends Goal {
        private int tick;
        private int duration;

        MedusaAttackGoal() {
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
            if (dist <= 10.0 && random.nextFloat() < 0.40f) {
                atk = ATK_WHIP_LASH;
            } else if (dist <= 8.0 && random.nextBoolean()) {
                atk = ATK_PRISM_CAGE;
            } else if (dist >= 7.0 && random.nextFloat() < 0.45f) {
                atk = ATK_VORTEX_PULL;
            } else {
                atk = ATK_NOVA_FLARE;
            }
            duration = maxAttackDuration(atk);
            tick = 0;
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
            if (target != null && (activeAttack() != ATK_WHIP_LASH || tick <= 13)) {
                getLookControl().setLookAt(target, 25.0f, 25.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }
            switch (activeAttack()) {
                case ATK_WHIP_LASH -> {
                    if (tick >= 4 && tick <= 17 && target != null) {
                        Vec3 away = new Vec3(getX() - target.getX(), 0.0, getZ() - target.getZ()).normalize().scale(3.5);
                        Vec3 move = target.position().add(away.x, 1.5, away.z).subtract(position());
                        getNavigation().stop();
                        setDeltaMovement(move.length() > 0.5 ? move.normalize().scale(0.5) : Vec3.ZERO);
                        hurtMarked = true;
                    }
                    if (tick == 18 || tick == 25) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.3f, 0.85f);
                        Vec3 look = Vec3.directionFromRotation(0.0f, getYRot());
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0), ChandelierMedusa.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double dy = e.getY() - getY();
                            if (diff.lengthSqr() <= 49.0 && dy >= -6.0 && dy <= 7.0 && (diff.lengthSqr() < 1e-4 || diff.normalize().dot(look) > 0.2)) {
                                e.hurt(damageSources().mobAttack(ChandelierMedusa.this), 11.0f);
                                Vec3 push = diff.normalize();
                                Shove.push(e, push.x * 1.1, 0.35, push.z * 1.1);
                            }
                        }
                    }
                }
                case ATK_PRISM_CAGE -> {
                    if (tick >= 12 && tick <= 26 && target != null) {
                        Vec3 move = new Vec3(target.getX() - getX(), (target.getY() + 2.5) - getY(), target.getZ() - getZ());
                        if (move.lengthSqr() > 0.25) {
                            setDeltaMovement(move.normalize().scale(0.32));
                            hurtMarked = true;
                        }
                    }
                    if (tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.4f, 0.8f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.1f, 1.1f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.5), ChandelierMedusa.this::strikes)) {
                            e.hurt(damageSources().magic(), 13.0f);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                        }
                    } else if (tick == 34) {
                        setDeltaMovement(0.0, 0.28, 0.0);
                    }
                }
                case ATK_NOVA_FLARE -> {
                    if (tick == 9) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.3f, 1.3f);
                    }
                    if (tick == 24) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5f, 1.15f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4f, 0.85f);
                        spawnNovaRing(server);
                    }
                }
                case ATK_VORTEX_PULL -> {
                    if (tick == 12 || tick == 24) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.3f, 0.75f);
                    }
                    if (tick >= 12 && tick <= 34 && tick % 2 == 0) {
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14.0), ChandelierMedusa.this::strikes)) {
                            Vec3 toMedusa = position().add(0.0, 2.0, 0.0).subtract(e.position());
                            double dist = toMedusa.length();
                            if (dist > 2.0 && dist <= 14.0) {
                                Vec3 pull = toMedusa.normalize().scale(0.28);
                                e.push(pull.x, Math.max(0.06, pull.y * 0.5), pull.z);
                                e.hurtMarked = true;
                            }
                        }
                    }
                    if (tick == 36) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.3f, 1.2f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.5), ChandelierMedusa.this::strikes)) {
                            e.hurt(damageSources().magic(), 10.0f);
                            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0));
                        }
                    }
                }
            }
        }
    }
}
