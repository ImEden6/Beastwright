package com.mervyn.beastwright.entity;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

import java.util.List;

public class WalkController<T extends LairBoss> extends AnimationController<T> {

    private final List<RawAnimation> walks;
    private double last = -1.0;

    public WalkController(List<RawAnimation> walks, AnimationStateHandler<T> handler) {
        super("move", LairBoss.MOVE_BLEND, handler);
        this.walks = walks;
    }

    @Override
    protected boolean checkControllerState(T boss, GeoRenderState renderState, AnimatableManager<T> manager, GeoModel<T> model) {
        boolean animating = super.checkControllerState(boss, renderState, manager, model);
        boolean walking = animating && playState == PlayState.CONTINUE && !isTransitioning() && walks.contains(currentRawAnimation);
        double now = walking ? getCurrentAnimationTime() * 20.0 : -1.0;
        if (walking && last >= 0.0 && !boss.unrendered() && boss.gait().landed(last, now)) {
            boss.step();
        }
        last = now;
        boss.renderedAt = boss.tickCount;
        return animating;
    }
}
