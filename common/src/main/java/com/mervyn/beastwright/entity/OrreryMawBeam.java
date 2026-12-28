package com.mervyn.beastwright.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class OrreryMawBeam extends Entity implements GeoEntity, Beam {

    public static final float MAX_RANGE = 32.0f;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(OrreryMawBeam.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(OrreryMawBeam.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(OrreryMawBeam.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(OrreryMawBeam.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(OrreryMawBeam.class, EntityDataSerializers.INT);

    private static final RawAnimation CHARGE_FIRE = RawAnimation.begin().thenPlay("charge").thenLoop("fire");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private float targetYaw;
    private float targetPitch;

    public OrreryMawBeam(EntityType<? extends OrreryMawBeam> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static Vec3 anchorFor(LivingEntity owner) {
        Vec3 forward = Vec3.directionFromRotation(0.0f, owner.getYRot());
        return new Vec3(owner.getX() + forward.x * 5.0, owner.getY() + 5.0, owner.getZ() + forward.z * 5.0);
    }

    public void configure(LivingEntity owner, float yaw, float pitch, int durationTicks) {
        entityData.set(DATA_OWNER, owner.getId());
        entityData.set(DATA_YAW, yaw);
        entityData.set(DATA_PITCH, pitch);
        entityData.set(DATA_DURATION, durationTicks);
        this.targetYaw = yaw;
        this.targetPitch = pitch;
    }

    public void aimAt(float yaw, float pitch) {
        this.targetYaw = yaw;
        this.targetPitch = pitch;
    }

    @Override
    public int ownerId() {
        return entityData.get(DATA_OWNER);
    }

    @Override
    public float beamYaw() {
        return entityData.get(DATA_YAW);
    }

    @Override
    public float beamPitch() {
        return entityData.get(DATA_PITCH);
    }

    @Override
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
        builder.define(DATA_DURATION, 40);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        int duration = entityData.get(DATA_DURATION);
        if (tickCount >= duration) {
            discard();
            return;
        }
        Entity owner = level().getEntity(entityData.get(DATA_OWNER));
        if (owner instanceof LivingEntity living) {
            if (!living.isAlive()) {
                discard();
                return;
            }
            Vec3 anchor = anchorFor(living);
            setPos(anchor.x, anchor.y, anchor.z);
        }

        float yaw = Mth.approachDegrees(beamYaw(), targetYaw, 3.0f);
        float pitch = Mth.approachDegrees(beamPitch(), targetPitch, 2.5f);
        entityData.set(DATA_YAW, yaw);
        entityData.set(DATA_PITCH, pitch);

        Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
        Vec3 start = position();
        Vec3 end = start.add(dir.scale(MAX_RANGE));
        HitResult hit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        float len = hit.getType() == HitResult.Type.MISS ? MAX_RANGE : (float) hit.getLocation().distanceTo(start);
        entityData.set(DATA_LENGTH, len);

        if (tickCount >= 7 && tickCount % 4 == 0 && level() instanceof ServerLevel server) {
            Vec3 tip = start.add(dir.scale(len));
            AABB box = new AABB(start, tip).inflate(1.5);
            for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(e, owner))) {
                Vec3 center = target.getBoundingBox().getCenter();
                if (distanceToSegment(center, start, tip) <= 1.0 + target.getBbWidth() * 0.4) {
                    target.hurtServer(server, owner instanceof LivingEntity l ? damageSources().mobAttack(l) : damageSources().magic(), 8.0f);
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
                }
            }
        }
    }

    private static boolean isValidTarget(LivingEntity entity, Entity owner) {
        if (entity == owner || entity instanceof OrreryLeviathan || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (owner instanceof LairBoss boss && !boss.strikes(entity)) {
            return false;
        }
        return !(entity instanceof Player player && player.isCreative());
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
        entityData.set(DATA_DURATION, input.getIntOr("Duration", 0));
        entityData.set(DATA_YAW, input.getFloatOr("Yaw", 0.0f));
        entityData.set(DATA_PITCH, input.getFloatOr("Pitch", 0.0f));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Duration", entityData.get(DATA_DURATION));
        output.putFloat("Yaw", beamYaw());
        output.putFloat("Pitch", beamPitch());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(MAX_RANGE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<OrreryMawBeam> controller = new AnimationController<>("beam", 0, state -> state.setAndContinue(CHARGE_FIRE));
        controller.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.keyframeData().getEffect(), e.keyframeData().getLocatorName()));
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
