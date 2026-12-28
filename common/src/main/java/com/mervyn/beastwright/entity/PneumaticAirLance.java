package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.registry.BWSounds;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class PneumaticAirLance extends Entity implements GeoEntity {

    public static final float MAX_RANGE = 28.0f;
    public static final int DEFAULT_DURATION = 8;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(PneumaticAirLance.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(PneumaticAirLance.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(PneumaticAirLance.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(PneumaticAirLance.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(PneumaticAirLance.class, EntityDataSerializers.INT);

    private static final RawAnimation LANCE = RawAnimation.begin().thenPlayAndHold("lance");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private boolean dealtDamage;

    public PneumaticAirLance(EntityType<? extends PneumaticAirLance> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static Vec3 anchorFor(LivingEntity owner) {
        Vec3 forward = Vec3.directionFromRotation(0.0f, owner.getYRot());
        return new Vec3(owner.getX() + forward.x * 6.0, owner.getY() + 3.6, owner.getZ() + forward.z * 6.0);
    }

    public void configure(LivingEntity owner, float yaw, float pitch, int durationTicks) {
        entityData.set(DATA_OWNER, owner.getId());
        entityData.set(DATA_YAW, yaw);
        entityData.set(DATA_PITCH, pitch);
        entityData.set(DATA_DURATION, Math.max(1, durationTicks));
    }

    public void configure(LivingEntity owner, float yaw, float pitch) {
        configure(owner, yaw, pitch, DEFAULT_DURATION);
    }

    public float beamYaw() {
        return entityData.get(DATA_YAW);
    }

    public float beamPitch() {
        return entityData.get(DATA_PITCH);
    }

    public float length() {
        return entityData.get(DATA_LENGTH);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_YAW, 0.0f);
        builder.define(DATA_PITCH, 0.0f);
        builder.define(DATA_LENGTH, MAX_RANGE);
        builder.define(DATA_DURATION, DEFAULT_DURATION);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount == 1) {
                ClientFxBridge.onParticleKeyframe(this, "pneumatic_air_lance", "lance_core");
            }
            return;
        }
        int duration = entityData.get(DATA_DURATION);
        if (tickCount >= duration) {
            discard();
            return;
        }

        Entity owner = level().getEntity(entityData.get(DATA_OWNER));
        Vec3 dir = Vec3.directionFromRotation(beamPitch(), beamYaw());
        Vec3 start = position();
        Vec3 end = start.add(dir.scale(MAX_RANGE));
        HitResult hit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        float len = hit.getType() == HitResult.Type.MISS ? MAX_RANGE : (float) hit.getLocation().distanceTo(start);
        entityData.set(DATA_LENGTH, len);

        if (!dealtDamage && level() instanceof ServerLevel server) {
            dealtDamage = true;
            server.playSound(null, start.x, start.y, start.z, BWSounds.PNEUMATIC_WYVERN_AIR_LANCE.get(), SoundSource.HOSTILE, 1.5f, 1.0f);
            Vec3 tip = start.add(dir.scale(len));
            AABB box = new AABB(start, tip).inflate(1.4);
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && !(e instanceof PneumaticWyvern) && e.isAlive()
                    && (!(owner instanceof LairKeeper keeper) || keeper.strikes(e)))) {
                Vec3 center = target.getBoundingBox().getCenter();
                if (distanceToSegment(center, start, tip) <= 1.0 + target.getBbWidth() * 0.4) {
                    target.hurtServer(server, owner instanceof LivingEntity l ? damageSources().mobAttack(l) : damageSources().magic(), 10.0f);
                    target.push(dir.x * 1.1, 0.25, dir.z * 1.1);
                    target.hurtMarked = true;
                }
            }
        }
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lenSq = ab.lengthSqr();
        if (lenSq < 1e-6) {
            return p.distanceTo(a);
        }
        double t = Mth.clamp(p.subtract(a).dot(ab) / lenSq, 0.0, 1.0);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    @Override
    public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getInt("Duration").ifPresent(d -> entityData.set(DATA_DURATION, Math.max(1, d)));
        entityData.set(DATA_YAW, input.getFloatOr("Yaw", 0.0f));
        entityData.set(DATA_PITCH, input.getFloatOr("Pitch", 0.0f));
        dealtDamage = input.getBooleanOr("DealtDamage", false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Duration", entityData.get(DATA_DURATION));
        output.putFloat("Yaw", beamYaw());
        output.putFloat("Pitch", beamPitch());
        output.putBoolean("DealtDamage", dealtDamage);
    }

    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(MAX_RANGE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<PneumaticAirLance> lance = new AnimationController<>("lance", 0, state -> state.setAndContinue(LANCE));
        lance.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.keyframeData().getEffect(), e.keyframeData().getLocatorName()));
        controllers.add(lance);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
