package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

public class KintsugiSerpentRenderer extends GeoEntityRenderer<KintsugiSerpent> {

    private static final ResourceLocation STAGE1_GEO = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "geo/entity/kintsugi_serpent_stage1.geo.json");
    private static final ResourceLocation STAGE2_GEO = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "geo/entity/kintsugi_serpent_stage2.geo.json");
    private static final ResourceLocation STAGE1_TEX = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage1.png");
    private static final ResourceLocation STAGE2_TEX = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage2.png");
    private static final ResourceLocation STAGE1_GLOW = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage1_glowmask.png");
    private static final ResourceLocation STAGE2_GLOW = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_serpent_stage2_glowmask.png");
    private static final ResourceLocation STAGE1_ANIM = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "animations/entity/kintsugi_serpent_stage1.animation.json");
    private static final ResourceLocation STAGE2_ANIM = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "animations/entity/kintsugi_serpent_stage2.animation.json");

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
        this.shadowRadius = 2.0f;
        addRenderLayer(new StageGlowmaskLayer(this));
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            KintsugiSerpent animatable,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender) {
            BedrockParticleEngine.updateLocators(animatable, model, LOCATORS);
        }
    }

    private static final class KintsugiSerpentModel extends GeoModel<KintsugiSerpent> {

        @Override
        public ResourceLocation getModelResource(KintsugiSerpent animatable) {
            return animatable.isStage2() ? STAGE2_GEO : STAGE1_GEO;
        }

        @Override
        public ResourceLocation getTextureResource(KintsugiSerpent animatable) {
            ResourceLocation texture = animatable.isStage2() ? STAGE2_TEX : STAGE1_TEX;
            return animatable.lightsOut() ? UnlitTexture.of(texture) : texture;
        }

        @Override
        public ResourceLocation getAnimationResource(KintsugiSerpent animatable) {
            return animatable.isStage2() ? STAGE2_ANIM : STAGE1_ANIM;
        }
    }

    private static final class StageGlowmaskLayer extends GlowmaskLayer<KintsugiSerpent> {

        private final RenderType stage1Glow = RenderType.eyes(STAGE1_GLOW);
        private final RenderType stage2Glow = RenderType.eyes(STAGE2_GLOW);

        StageGlowmaskLayer(GeoRenderer<KintsugiSerpent> renderer) {
            super(renderer, STAGE1_GLOW);
        }

        @Override
        public void render(
                PoseStack poseStack,
                KintsugiSerpent animatable,
                BakedGeoModel bakedModel,
                RenderType renderType,
                MultiBufferSource bufferSource,
                VertexConsumer buffer,
                float partialTick,
                int packedLight,
                int packedOverlay
        ) {
            if (animatable.lightsOut()) {
                return;
            }
            RenderType glowType = animatable.isStage2() ? stage2Glow : stage1Glow;
            VertexConsumer glowBuffer = bufferSource.getBuffer(glowType);
            getRenderer().reRender(
                    bakedModel,
                    poseStack,
                    bufferSource,
                    animatable,
                    glowType,
                    glowBuffer,
                    partialTick,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    0xFFFFFFFF
            );
        }
    }
}
