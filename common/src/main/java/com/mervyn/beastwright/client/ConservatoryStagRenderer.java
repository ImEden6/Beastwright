package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ConservatoryStagRenderer extends GeoEntityRenderer<ConservatoryStag> {

    private static final String[] LOCATORS = {
            "fetlock_fl", "fetlock_fr", "fetlock_rl", "fetlock_rr",
            "heart_core_focus", "jaw_vent",
            "lantern_l_inner", "lantern_l_outer", "lantern_r_inner", "lantern_r_outer",
            "stomp_center"
    };

    public ConservatoryStagRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "conservatory_stag")));
        this.shadowRadius = 1.5f;
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/conservatory_stag_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            ConservatoryStag animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.0f, heightScale * 1.0f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            ConservatoryStag animatable,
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
}
