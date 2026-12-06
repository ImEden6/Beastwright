package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.KintsugiMoltenBeam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KintsugiMoltenBeamRenderer extends GeoEntityRenderer<KintsugiMoltenBeam> {

    public KintsugiMoltenBeamRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "kintsugi_molten_beam")));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/kintsugi_molten_beam_glowmask.png")));
    }

    @Override
    public RenderType getRenderType(KintsugiMoltenBeam animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            KintsugiMoltenBeam animatable,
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
            float zScale = Math.max(0.1f, animatable.length() / 15.0f);
            model.getBone("beam_core").ifPresent(b -> {
                b.setPosZ(-1.0f);
                b.setScaleZ(zScale * (240.0f / 242.0f));
            });
            model.getBone("beam_sheath").ifPresent(b -> b.setScaleZ(zScale));
        }
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            KintsugiMoltenBeam animatable,
            GeoBone bone,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        if (isReRender && bone.getName().equals("beam_sheath")) {
            return;
        }
        int renderColour = bone.getName().equals("beam_sheath") ? 0x66FFFFFF : colour;
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColour);
    }
}
