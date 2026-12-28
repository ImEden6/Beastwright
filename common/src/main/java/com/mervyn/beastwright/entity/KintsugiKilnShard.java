package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.registry.BWSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class KintsugiKilnShard extends Entity implements GeoEntity {

    public static final int DEFAULT_DURATION = 80;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(KintsugiKilnShard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(KintsugiKilnShard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(KintsugiKilnShard.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(KintsugiKilnShard.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("spin");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 velocity = Vec3.ZERO;

    public KintsugiKilnShard(EntityType<? extends KintsugiKilnShard> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(@Nullable LivingEntity owner, Vec3 velocity, int durationTicks) {
        entityData.set(DATA_OWNER, owner != null ? owner.getId() : -1);
        entityData.set(DATA_DURATION, durationTicks);
        this.velocity = velocity;
        setDeltaMovement(velocity);
        if (velocity.lengthSqr() > 1e-6) {
            float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0f;
            float pitch = (float) -(Mth.atan2(velocity.y, Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z)) * Mth.RAD_TO_DEG);
            entityData.set(DATA_YAW, yaw);
            entityData.set(DATA_PITCH, pitch);
        }
    }

    public void configure(@Nullable LivingEntity owner, Vec3 velocity) {
        configure(owner, velocity, DEFAULT_DURATION);
    }

    public float shardYaw() {
        return entityData.get(DATA_YAW);
    }

    public float shardPitch() {
        return entityData.get(DATA_PITCH);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_DURATION, DEFAULT_DURATION);
        builder.define(DATA_YAW, 0.0f);
        builder.define(DATA_PITCH, 0.0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0.0, 0.01, 0.0);
            }
            if (tickCount % 5 == 0) {
                level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            }
            return;
        }
        int duration = entityData.get(DATA_DURATION);
        if (tickCount >= duration) {
            discard();
            return;
        }
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        Vec3 start = position();
        Vec3 next = start.add(velocity);

        HitResult blockHit = level().clip(new ClipContext(start, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            Vec3 hitPos = blockHit.getLocation();
            server.playSound(null, hitPos.x, hitPos.y, hitPos.z, BWSounds.KINTSUGI_SERPENT_SHARD_BREAK.get(), SoundSource.HOSTILE, 0.9f, 1.0f);
            discard();
            return;
        }

        Entity owner = level().getEntity(entityData.get(DATA_OWNER));
        AABB sweep = new AABB(start, next).inflate(0.65);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, sweep, e -> isValidTarget(e, owner))) {
            target.hurtServer(server, owner instanceof LivingEntity living ? damageSources().mobAttack(living) : damageSources().magic(), 8.0f);
            target.igniteForTicks(60);
            server.playSound(null, target.getX(), target.getY(), target.getZ(), BWSounds.KINTSUGI_SERPENT_SHARD_BREAK.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
            discard();
            return;
        }

        setDeltaMovement(velocity);
        setPos(next.x, next.y, next.z);
    }

    private static boolean isValidTarget(LivingEntity entity, @Nullable Entity owner) {
        if (entity == owner || entity instanceof KintsugiSerpent || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (owner instanceof LairBoss boss && !boss.strikes(entity)) {
            return false;
        }
        return !(entity instanceof Player player && player.isCreative());
    }

    @Override
    public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getInt("Duration").ifPresent(d -> entityData.set(DATA_DURATION, d));
        entityData.set(DATA_YAW, input.getFloatOr("Yaw", 0.0f));
        entityData.set(DATA_PITCH, input.getFloatOr("Pitch", 0.0f));
        velocity = new Vec3(input.getDoubleOr("VelX", 0.0), input.getDoubleOr("VelY", 0.0), input.getDoubleOr("VelZ", 0.0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Duration", entityData.get(DATA_DURATION));
        output.putFloat("Yaw", shardYaw());
        output.putFloat("Pitch", shardPitch());
        output.putDouble("VelX", velocity.x);
        output.putDouble("VelY", velocity.y);
        output.putDouble("VelZ", velocity.z);
    }

    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.0);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("shard", 0, state -> state.setAndContinue(SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
