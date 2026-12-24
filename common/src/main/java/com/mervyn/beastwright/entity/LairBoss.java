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

import java.util.ArrayList;
import java.util.List;

public abstract class LairBoss extends Monster implements GeoEntity {

    private static final double FLOOR_DROP = 3.0;
    private static final float BODY_TURN = 20.0f;
    private static final int LIGHTS_FLICKER = 12;
    private static final int LIGHTS_OUT = 34;
    private static final double DEAD_FALL = 0.04;

    private final List<BossPart> spawnedParts = new ArrayList<>();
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
