package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LighthouseBastionRenderer extends GeoEntityRenderer<LighthouseBastion> {

    private static final String[] LOCATORS = {
            "anchor_fluke", "beacon_core", "foot_bl", "foot_br", "foot_fl", "foot_fr", "jaw_bite", "lantern_front", "spire_tip"
    };

    public LighthouseBastionRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lighthouse_bastion")));
        this.shadowRadius = 4.2f;
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/lighthouse_bastion_glowmask.png")));
    }

    @Override
    public boolean shouldShowName(LighthouseBastion animatable) {
        return super.shouldShowName(animatable) || animatable.hasCustomName() && Minecraft.renderNames()
                && entityRenderDispatcher.crosshairPickEntity instanceof BossPart part && part.boss() == animatable;
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            LighthouseBastion animatable,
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
