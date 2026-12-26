package com.mervyn.beastwright.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;

public class AnglerHypnoRing extends Entity implements GeoEntity {

    public static final int DEFAULT_DURATION = 14;
    private static final double START_RADIUS = 1.0;
    private static final double END_RADIUS = 8.5;
    private static final double RING_THICKNESS = 1.8;
    private static final double VERTICAL_BAND = 3.5;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(AnglerHypnoRing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(AnglerHypnoRing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_YAW = SynchedEntityData.defineId(AnglerHypnoRing.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(AnglerHypnoRing.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation FLASH = RawAnimation.begin().thenPlayAndHold("flash");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<Integer> hitEntities = new HashSet<>();

    public AnglerHypnoRing(EntityType<? extends AnglerHypnoRing> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(@Nullable LivingEntity owner, float yaw, float pitch, int durationTicks) {
        entityData.set(DATA_OWNER, owner != null ? owner.getId() : -1);
        entityData.set(DATA_YAW, yaw);
        entityData.set(DATA_PITCH, pitch);
        entityData.set(DATA_DURATION, Math.max(1, durationTicks));
    }

    public void configure(@Nullable LivingEntity owner, int durationTicks) {
        configure(owner, owner != null ? owner.getYRot() : 0.0f, owner != null ? owner.getXRot() : 0.0f, durationTicks);
    }

    public void configure(@Nullable LivingEntity owner) {
        configure(owner, DEFAULT_DURATION);
    }

    public float ringYaw() {
        return entityData.get(DATA_YAW);
    }

    public float ringPitch() {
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
        int duration = entityData.get(DATA_DURATION);
        double progress = Mth.clamp((double) tickCount / Math.max(1, duration - 1), 0.0, 1.0);
        double radius = Mth.lerp(progress, START_RADIUS, END_RADIUS);

        if (level().isClientSide) {
            spawnClientParticles(radius);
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
        AABB scan = getBoundingBox().inflate(radius + RING_THICKNESS, VERTICAL_BAND, radius + RING_THICKNESS);
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, scan, e -> isValidTarget(e, owner))) {
            if (hitEntities.contains(entity.getId())) {
                continue;
            }
            double dx = entity.getX() - getX();
            double dz = entity.getZ() - getZ();
            double horizDist = Math.sqrt(dx * dx + dz * dz);
            double dy = Math.abs((entity.getY() + entity.getBbHeight() * 0.5) - getY());
            if (dy <= VERTICAL_BAND && Math.abs(horizDist - radius) <= RING_THICKNESS) {
                hitEntities.add(entity.getId());
                entity.hurt(owner instanceof LivingEntity l ? damageSources().mobAttack(l) : damageSources().magic(), 10.0f);
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                if (horizDist > 0.1) {
                    Shove.push(entity, (dx / horizDist) * 0.9, 0.25, (dz / horizDist) * 0.9);
                }
            }
        }
    }

    private static boolean isValidTarget(LivingEntity entity, @Nullable Entity owner) {
        if (entity == owner || entity instanceof BathysphereAngler || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (owner instanceof LairKeeper keeper && !keeper.strikes(entity)) {
            return false;
        }
        return !(entity instanceof Player player && player.isCreative());
    }

    private void spawnClientParticles(double radius) {
        int points = 8;
        double baseAngle = tickCount * 0.4;
        for (int i = 0; i < points; i++) {
            double angle = baseAngle + (Math.PI * 2.0 * i) / points;
            double px = getX() + Math.cos(angle) * radius;
            double pz = getZ() + Math.sin(angle) * radius;
            level().addParticle(ParticleTypes.GLOW, px, getY(), pz, Math.cos(angle) * 0.06, 0.02, Math.sin(angle) * 0.06);
        }
        if (tickCount == 1) {
            ClientFxBridge.onParticleKeyframe(this, "lure_hypno_flash", "");
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Duration")) {
            entityData.set(DATA_DURATION, Math.max(1, tag.getInt("Duration")));
        }
        entityData.set(DATA_YAW, tag.getFloat("Yaw"));
        entityData.set(DATA_PITCH, tag.getFloat("Pitch"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Duration", entityData.get(DATA_DURATION));
        tag.putFloat("Yaw", ringYaw());
        tag.putFloat("Pitch", ringPitch());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(END_RADIUS);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<AnglerHypnoRing> controller = new AnimationController<>(this, "flash", 0, state -> state.setAndContinue(FLASH));
        controller.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
