package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PneumaticAirLanceRenderer extends GeoEntityRenderer<PneumaticAirLance> {

    private static final String[] LOCATORS = {
            "lance_core", "mach_ring_1", "mach_ring_2", "mach_ring_3"
    };

    public PneumaticAirLanceRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(new ResourceLocation(Constants.MOD_ID, "pneumatic_air_lance")));
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, new ResourceLocation(Constants.MOD_ID, "textures/entity/pneumatic_air_lance_glowmask.png")));
    }

    @Override
    public RenderType getRenderType(PneumaticAirLance animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            PneumaticAirLance animatable,
            BakedGeoModel model,
            @Nullable MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-animatable.beamYaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(animatable.beamPitch()));
            float zScale = Math.max(0.1f, animatable.length() / 14.0f);
            model.getBone("root").ifPresent(b -> b.setScaleZ(zScale));
        }
    }
}
