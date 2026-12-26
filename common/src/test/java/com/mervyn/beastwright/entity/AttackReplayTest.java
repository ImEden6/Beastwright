package com.mervyn.beastwright.entity;

import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.event.data.CustomInstructionKeyframeData;
import software.bernie.geckolib.core.keyframe.event.data.ParticleKeyframeData;
import software.bernie.geckolib.core.keyframe.event.data.SoundKeyframeData;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttackReplayTest {

    private static final RawAnimation BREATH = RawAnimation.begin().thenPlay("breath");

    private static final class Boss implements GeoAnimatable {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public double getTick(Object object) {
            return 0.0;
        }
    }

    private static final class Model extends GeoModel<Boss> {
        @Override
        public ResourceLocation getModelResource(Boss boss) {
            return null;
        }

        @Override
        public ResourceLocation getTextureResource(Boss boss) {
            return null;
        }

        @Override
        public ResourceLocation getAnimationResource(Boss boss) {
            return null;
        }

        @Override
        public Animation getAnimation(Boss boss, String name) {
            ParticleKeyframeData[] steam = {new ParticleKeyframeData(13.0, "steam_breath_jet", "breath_origin", "")};
            return new Animation(name, 48.0, Animation.LoopType.PLAY_ONCE, new BoneAnimation[0],
                    new Animation.Keyframes(new SoundKeyframeData[0], steam, new CustomInstructionKeyframeData[0]));
        }
    }

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static int jets() {
        Boss boss = new Boss();
        Model model = new Model();
        boolean[] attacking = new boolean[1];
        int[] jets = new int[1];
        AnimationController<Boss> action = new AnimationController<>(boss, "action", 2,
                state -> attacking[0] ? state.setAndContinue(BREATH) : LairBoss.rest(state));
        action.setParticleKeyframeHandler(e -> jets[0]++);
        for (int tick = 0; tick < 240; tick++) {
            attacking[0] = tick % 80 >= 32;
            AnimationState<Boss> state = new AnimationState<>(boss, 0.0f, 0.0f, 0.0f, false).withController(action);
            action.process(model, state, Map.of(), Map.of(), tick, false);
        }
        return jets[0];
    }

    @Test
    void sameAttackPlaysEveryTime() {
        assertEquals(3, jets());
    }
}
