package com.mervyn.beastwright.entity;

import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.cache.animation.Animation;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.RawAnimation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.keyframeevent.CustomInstructionKeyframeData;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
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
    }

    private static final class Model extends GeoModel<Boss> {
        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return null;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return null;
        }

        @Override
        public Identifier getAnimationResource(Boss boss) {
            return null;
        }

        @Override
        public Animation getBakedAnimation(Boss boss, String name) {
            ParticleKeyframeData[] steam = {new ParticleKeyframeData(0.65, "steam_breath_jet", "breath_origin")};
            return Animation.create(name, 2.4, LoopType.PLAY_ONCE, new BoneAnimation[0],
                    new Animation.KeyframeMarkers(new SoundKeyframeData[0], steam, new CustomInstructionKeyframeData[0]));
        }
    }

    private record Frame(Map<DataTicket<?>, Object> getDataMap, double getAnimatableAge) implements GeoRenderState {
        @Override
        public float getPartialTick() {
            return 0.0f;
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
        AnimatableManager<Boss> manager = boss.cache.getManagerForId(0);
        AnimationController<Boss> action = new AnimationController<>("action", 2,
                state -> attacking[0] ? state.setAndContinue(BREATH) : PlayState.STOP);
        action.setParticleKeyframeHandler(e -> jets[0]++);
        for (int tick = 0; tick < 240; tick++) {
            attacking[0] = tick % 80 >= 32;
            action.extractControllerState(boss, new Frame(new HashMap<>(), tick), manager, null, model);
        }
        return jets[0];
    }

    @Test
    void sameAttackPlaysEveryTime() {
        assertEquals(3, jets());
    }
}
