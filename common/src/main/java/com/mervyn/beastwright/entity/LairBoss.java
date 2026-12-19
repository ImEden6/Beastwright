package com.mervyn.beastwright.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;

import java.util.ArrayList;
import java.util.List;

public abstract class LairBoss extends Monster implements GeoEntity {

    private static final double FLOOR_DROP = 3.0;
    private static final float BODY_TURN = 20.0f;

    private final List<BossPart> spawnedParts = new ArrayList<>();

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

    public boolean partsPickable() {
        return isPickable();
    }

    public boolean partsSolid() {
        return canBeCollidedWith();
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
        if (level() instanceof ServerLevel server) {
            tickParts(server);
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
