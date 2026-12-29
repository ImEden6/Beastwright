package com.mervyn.beastwright.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class KintsugiSerpentRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<KintsugiSerpent, R> {

    private static final DataTicket<Boolean> STAGE_2 = DataTicket.create("beastwright_stage_2", Boolean.class);
    private static final Identifier STAGE1 = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "entity/kintsugi_serpent_stage1");
    private static final Identifier STAGE2 = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "entity/kintsugi_serpent_stage2");
    private static final Identifier STAGE1_TEX = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage1.png");
    private static final Identifier STAGE2_TEX = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage2.png");
    private static final Identifier STAGE1_GLOW = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage1_glowmask.png");
    private static final Identifier STAGE2_GLOW = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage2_glowmask.png");

    private static final String[] LOCATORS = {
            "censer_vent_lower",
            "censer_vent_upper",
            "coil_slam_center",
            "core_kiln",
            "halo_focus",
            "mouth_kiln",
            "tail_rattle_tip"
    };

    public KintsugiSerpentRenderer(EntityRendererProvider.Context context) {
        super(context, new KintsugiSerpentModel());
        withScale(BossScale.of("kintsugi_serpent"));
        this.shadowRadius = 2.0f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new StageGlowmaskLayer<>(this));
    }

    private static final class KintsugiSerpentModel extends GeoModel<KintsugiSerpent> {

        @Override
        public void addAdditionalStateData(KintsugiSerpent animatable, @Nullable Object relatedObject, GeoRenderState state) {
            state.addGeckolibData(STAGE_2, animatable.isStage2());
            state.addGeckolibData(BossModel.LIGHTS_OUT, animatable.lightsOut());
        }

        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return state.getGeckolibData(STAGE_2) ? STAGE2 : STAGE1;
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            boolean stage2 = state.getGeckolibData(STAGE_2);
            Identifier texture = stage2 ? STAGE2_TEX : STAGE1_TEX;
            return state.getGeckolibData(BossModel.LIGHTS_OUT) ? UnlitTexture.of(texture, stage2 ? BossModel.DEAD_TRIM : BossModel.DEAD_LAMPS, 1.0f) : texture;
        }

        @Override
        public Identifier getAnimationResource(KintsugiSerpent animatable) {
            return animatable.isStage2() ? STAGE2 : STAGE1;
        }
    }

    private static final class StageGlowmaskLayer<R extends GeoRenderState> extends GlowmaskLayer<KintsugiSerpent, R> {

        StageGlowmaskLayer(GeoRenderer<KintsugiSerpent, Void, R> renderer) {
            super(renderer, STAGE1_GLOW);
        }

        @Override
        protected Identifier getTextureResource(R state) {
            return state.getGeckolibData(STAGE_2) ? STAGE2_GLOW : STAGE1_GLOW;
        }
    }
}
