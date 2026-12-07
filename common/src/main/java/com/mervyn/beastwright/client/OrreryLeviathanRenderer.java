package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class OrreryLeviathanRenderer extends GeoEntityRenderer<OrreryLeviathan> {

    private static final float MODEL_SCALE = 1.3f;

    private static final String[] LOCATORS = {
            "core_focus", "maw_beam", "wingtip_l", "wingtip_r", "tail_tip"
    };

    public OrreryLeviathanRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "orrery_leviathan")));
        this.shadowRadius = 2.6f;
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/orrery_leviathan_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            OrreryLeviathan animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * MODEL_SCALE, heightScale * MODEL_SCALE, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            OrreryLeviathan animatable,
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
