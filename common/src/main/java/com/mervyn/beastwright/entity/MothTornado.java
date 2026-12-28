package com.mervyn.beastwright.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import java.util.Comparator;

public class MothTornado extends Entity implements GeoEntity {

    public static final int DEFAULT_DURATION = 100;
    private static final double PULL_RADIUS = 3.2;
    private static final double DAMAGE_RADIUS = 1.8;
    private static final double HOME_RANGE = 16.0;
    private static final double MOVE_SPEED = 0.22;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(MothTornado.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(MothTornado.class, EntityDataSerializers.INT);

    private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("spin");
    private static final RawAnimation DISSIPATE = RawAnimation.begin().thenPlayAndHold("dissipate");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 driftVelocity = Vec3.ZERO;

    public MothTornado(EntityType<? extends MothTornado> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(@Nullable LivingEntity owner, Vec3 velocity, int durationTicks) {
        entityData.set(DATA_OWNER, owner != null ? owner.getId() : -1);
        entityData.set(DATA_DURATION, durationTicks);
        this.driftVelocity = velocity;
        setDeltaMovement(velocity);
    }

    public void configure(@Nullable LivingEntity owner, Vec3 velocity) {
        configure(owner, velocity, DEFAULT_DURATION);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_DURATION, DEFAULT_DURATION);
    }

    @Override
    public void tick() {
        super.tick();
        int duration = entityData.get(DATA_DURATION);
        if (level().isClientSide()) {
            spawnClientParticles();
            return;
        }
        if (tickCount >= duration) {
            discard();
            return;
        }
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        Entity owner = level().getEntity(entityData.get(DATA_OWNER));
        LivingEntity target = findNearestTarget(server, owner);
        if (target != null) {
            Vec3 toTarget = new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ());
            double lenSq = toTarget.lengthSqr();
            if (lenSq > 0.04) {
                Vec3 desired = toTarget.normalize().scale(MOVE_SPEED);
                driftVelocity = driftVelocity.lerp(desired, 0.08);
            }
        }

        if (driftVelocity.lengthSqr() > 1e-6) {
            setDeltaMovement(driftVelocity);
            setPos(getX() + driftVelocity.x, getY() + driftVelocity.y, getZ() + driftVelocity.z);
        }

        AABB pullBox = getBoundingBox().inflate(PULL_RADIUS);
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, pullBox, e -> isValidTarget(e, owner))) {
            double dx = getX() - entity.getX();
            double dz = getZ() - entity.getZ();
            double horizDist = Math.sqrt(dx * dx + dz * dz);
            if (horizDist <= PULL_RADIUS && entity.getY() >= getY() - 1.0 && entity.getY() <= getY() + 4.4) {
                double pull = horizDist > 0.25 ? 0.08 / horizDist : 0.0;
                entity.push(dx * pull, 0.12, dz * pull);
                entity.hurtMarked = true;
                if (tickCount % 10 == 0 && horizDist <= DAMAGE_RADIUS) {
                    entity.hurtServer(server, damageSources().magic(), owner instanceof LairBoss boss ? boss.dealt(4.0f) : 4.0f);
                }
            }
        }
    }

    private LivingEntity findNearestTarget(ServerLevel server, @Nullable Entity owner) {
        return server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HOME_RANGE), e -> isValidTarget(e, owner))
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
    }

    private static boolean isValidTarget(LivingEntity entity, @Nullable Entity owner) {
        if (entity == owner || entity instanceof StainedGlassMoth || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (owner instanceof LairBoss boss && !boss.strikes(entity)) {
            return false;
        }
        return !(entity instanceof Player player && player.isCreative());
    }

    private void spawnClientParticles() {
        double angle = tickCount * 0.65;
        if (tickCount % 2 == 0) {
            double yOff = random.nextDouble() * 3.6;
            double radius = 0.35 + (yOff / 3.6) * 0.75;
            double px = getX() + Math.cos(angle) * radius;
            double pz = getZ() + Math.sin(angle) * radius;
            level().addParticle(ParticleTypes.CLOUD, px, getY() + yOff, pz, -Math.sin(angle) * 0.06, 0.05, Math.cos(angle) * 0.06);
        }
        if (tickCount % 4 == 0) {
            double yOff = 0.8 + random.nextDouble() * 2.8;
            double radius = 0.45 + (yOff / 3.6) * 0.65;
            double px = getX() + Math.cos(-angle) * radius;
            double pz = getZ() + Math.sin(-angle) * radius;
            level().addParticle(ParticleTypes.END_ROD, px, getY() + yOff, pz, 0.0, 0.04, 0.0);
        }
        if (tickCount % 12 == 0) {
            ClientFxBridge.onParticleKeyframe(this, "cathedral_moth_dust", "");
        }
    }

    @Override
    public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getInt("Duration").ifPresent(d -> entityData.set(DATA_DURATION, d));
        driftVelocity = new Vec3(input.getDoubleOr("DriftX", 0.0), input.getDoubleOr("DriftY", 0.0), input.getDoubleOr("DriftZ", 0.0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Duration", entityData.get(DATA_DURATION));
        output.putDouble("DriftX", driftVelocity.x);
        output.putDouble("DriftY", driftVelocity.y);
        output.putDouble("DriftZ", driftVelocity.z);
    }

    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("tornado", 2, state -> {
            int remaining = entityData.get(DATA_DURATION) - tickCount;
            if (remaining <= 10) {
                return state.setAndContinue(DISSIPATE);
            }
            return state.setAndContinue(SPIN);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
