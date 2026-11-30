package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.MothPrismBeam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MothPrismBeamRenderer extends GeoEntityRenderer<MothPrismBeam> {

    public MothPrismBeamRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "moth_prism_beam")));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/moth_prism_beam_glowmask.png")));
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            MothPrismBeam animatable,
            BakedGeoModel model,
            @Nullable MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-animatable.beamYaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(animatable.beamPitch()));
            model.getBone("rose_halo").ifPresent(b -> b.setHidden(true));
            float zScale = Math.max(0.1f, animatable.length() / 8.0f);
            model.getBone("beam_core").ifPresent(b -> b.setScaleZ(zScale * (128.0f / 130.0f)));
            model.getBone("beam_sheath").ifPresent(b -> b.setScaleZ(zScale));
        }
    }
}
