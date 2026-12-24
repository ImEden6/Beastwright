package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.Beam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BeamRenderer<T extends Entity & GeoEntity & Beam> extends GeoEntityRenderer<T> {

    private final float piece;

    public BeamRenderer(EntityRendererProvider.Context context, String id, float piece) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, id)));
        this.piece = piece;
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/" + id + "_glowmask.png")));
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            T animatable,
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
        }
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            T animatable,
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
        String name = bone.getName();
        boolean sheath = name.equals("beam_sheath");
        if (isReRender && sheath) {
            return;
        }
        if (!isReRender && (name.startsWith("ring_") || name.startsWith("planet_") || name.startsWith("chip_"))) {
            renderType = RenderType.entityCutoutNoCull(getTextureLocation(animatable));
            buffer = bufferSource.getBuffer(renderType);
            packedLight = LightTexture.pack(15, 0);
        }
        int renderColour = sheath ? 0x66FFFFFF : colour;
        boolean beam = name.equals("beam");
        int pieces = beam ? Math.max(1, Math.round(animatable.length() / piece)) : 1;
        float step = animatable.length() / pieces;
        for (int i = 0; i < pieces; i++) {
            poseStack.pushPose();
            if (beam) {
                poseStack.translate(0.0f, 0.0f, -step * i);
                poseStack.scale(1.0f, 1.0f, step / piece);
            }
            super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, renderColour);
            poseStack.popPose();
        }
    }
}
