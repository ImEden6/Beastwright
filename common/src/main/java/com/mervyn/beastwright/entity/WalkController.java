package com.mervyn.beastwright.entity;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.model.GeoModel;

import java.util.List;
import java.util.Map;

public class WalkController<T extends LairBoss> extends AnimationController<T> {

    private final List<RawAnimation> walks;
    private double last = -1.0;

    public WalkController(T boss, List<RawAnimation> walks, AnimationStateHandler<T> handler) {
        super(boss, "move", LairBoss.MOVE_BLEND, handler);
        this.walks = walks;
    }

    @Override
    public void process(GeoModel<T> model, AnimationTest<T> state, Map<String, GeoBone> bones, Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        boolean walking = animationState == State.RUNNING && walks.contains(currentRawAnimation);
        double now = walking ? getAnimationSpeed() * (seekTime - tickOffset) : -1.0;
        if (walking && last >= 0.0 && !animatable.unrendered() && animatable.gait().landed(last, now)) {
            animatable.step();
        }
        last = now;
        animatable.renderedAt = animatable.tickCount;
    }
}
