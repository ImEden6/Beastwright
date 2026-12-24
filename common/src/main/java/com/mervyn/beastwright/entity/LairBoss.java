package com.mervyn.beastwright.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.keyframe.event.ParticleKeyframeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public abstract class LairBoss extends Monster implements GeoEntity {

    protected static final int MOVE_BLEND = 4;
    protected static final int ACTION_BLEND = 2;
    private static final double FLOOR_DROP = 3.0;
    private static final float BODY_TURN = 20.0f;
    private static final int LIGHTS_FLICKER = 12;
    private static final int LIGHTS_OUT = 34;
    private static final double DEAD_FALL = 0.04;

    private record Puff(String effect, String locator, Supplier<Vec3> aim, boolean attack, int due) {
    }

    private final List<BossPart> spawnedParts = new ArrayList<>();
    private final List<Puff> puffs = new ArrayList<>();
    protected int renderedAt;
    private int dyingTicks;

    protected LairBoss(EntityType<? extends LairBoss> type, Level level) {
        super(type, level);
        this.lookControl = new LookControl(this) {
            @Override
            public void tick() {
                if (activeAttack() == 0 || isLookingAtTarget()) {
                    super.tick();
                }
            }
        };
    }

    public abstract int activeAttack();

    public boolean lightsOut() {
        return dyingTicks > LIGHTS_OUT || dyingTicks > LIGHTS_FLICKER && dyingTicks / 4 % 2 == 1;
    }

    protected void dropDead(int from) {
        if (!level().isClientSide && dyingTicks > from) {
            move(MoverType.SELF, new Vec3(0.0, (from - dyingTicks) * DEAD_FALL, 0.0));
        }
    }

    // GeckoLib fires keyframes early by the controller's blend time
    protected void puff(ParticleKeyframeEvent<?> event) {
        puff(event, MOVE_BLEND, event.getKeyframeData().getLocator(), () -> null, false);
    }

    protected void puffAttack(ParticleKeyframeEvent<?> event) {
        puffAttack(event, event.getKeyframeData().getLocator(), () -> null);
    }

    protected void puffAttack(ParticleKeyframeEvent<?> event, String locator, Supplier<Vec3> aim) {
        puff(event, ACTION_BLEND, locator, aim, true);
    }

    private void puff(ParticleKeyframeEvent<?> event, int blend, String locator, Supplier<Vec3> aim, boolean attack) {
        double early = event.getKeyframeData().getStartTick() + blend - event.getAnimationTick();
        double now = getAnimatableInstanceCache().getManagerForId(getId()).getLastUpdateTime();
        int due = Mth.ceil(now + early / event.getController().getAnimationSpeed());
        puffs.add(new Puff(event.getKeyframeData().getEffect(), locator, aim, attack, due));
    }

    private boolean puffed(Puff puff) {
        if (tickCount < puff.due()) {
            return false;
        }
        if (!puff.attack() || !isDeadOrDying()) {
            ClientFxBridge.onParticleKeyframe(this, puff.effect(), puff.locator(), puff.aim());
        }
        return true;
    }

    public boolean partsPickable() {
        return isPickable();
    }

    public boolean partsSolid() {
        return canBeCollidedWith();
    }

    @Nullable
    protected Gait gait() {
        return null;
    }

    protected float walkSpeed() {
        return 1.0f;
    }

    protected void step() {
        if (!isSilent()) {
            level().playLocalSound(getX(), getY(), getZ(), gait().step().get(), getSoundSource(), 1.5f, getVoicePitch(), false);
        }
    }

    // GeckoLib only animates bosses on screen, so steps behind the player come from here
    private void stepUnrendered() {
        float last = (tickCount - 1) * walkSpeed() % gait().length();
        float now = tickCount * walkSpeed() % gait().length();
        if (isAlive() && onGround() && Math.hypot(getX() - xo, getZ() - zo) > 0.02 && gait().landed(last, now)) {
            step();
        }
    }

    public boolean unrendered() {
        return tickCount - renderedAt > 3;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (gait() == null) {
            super.playStepSound(pos, state);
        }
    }

    @Override
    protected float getSoundVolume() {
        return 2.0f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    public static PlayState rest(AnimationState<?> state) {
        state.resetCurrentAnimation();
        return PlayState.STOP;
    }

    protected List<BossPart.Shape> parts() {
        return List.of();
    }

    public boolean strikes(LivingEntity e) {
        if (e == this || !e.isAlive()) {
            return false;
        }
        boolean sameFloor = e.getY() >= getY() - FLOOR_DROP && e.getY() <= strikeCeiling();
        return sameFloor || hasLineOfSight(e);
    }

    protected double strikeCeiling() {
        return getBoundingBox().maxY;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && activeAttack() != 0) {
            setYRot(getYHeadRot());
        }
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        if (activeAttack() == 0) {
            return super.tickHeadTurn(yRot, animStep);
        }
        yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), BODY_TURN);
        return animStep;
    }

    @Override
    public void tick() {
        super.tick();
        if (isDeadOrDying()) {
            dyingTicks++;
        }
        puffs.removeIf(this::puffed);
        if (level() instanceof ServerLevel server) {
            tickParts(server);
        } else if (gait() != null && unrendered()) {
            stepUnrendered();
        }
    }

    private void tickParts(ServerLevel server) {
        int count = isAlive() ? parts().size() : 0;
        while (spawnedParts.size() > count) {
            spawnedParts.removeLast().discard();
        }
        for (int i = 0; i < count; i++) {
            if (i < spawnedParts.size() && !spawnedParts.get(i).isRemoved()) {
                spawnedParts.get(i).follow();
                continue;
            }
            BossPart part = new BossPart(this, i);
            part.follow();
            if (i < spawnedParts.size()) {
                spawnedParts.set(i, part);
            } else {
                spawnedParts.add(part);
            }
            server.addFreshEntity(part);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        spawnedParts.forEach(BossPart::discard);
        spawnedParts.clear();
    }
}
