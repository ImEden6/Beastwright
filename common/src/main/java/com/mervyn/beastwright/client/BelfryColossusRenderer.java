package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BelfryColossusRenderer extends GeoEntityRenderer<BelfryColossus> {

    private static final String[] LOCATORS = {
            "bell_mouth", "crusher_impact", "grapple_tip", "shell_slam_center",
            "spire_rafter_top", "window_beam_front", "window_beam_side"
    };

    public BelfryColossusRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("belfry_colossus"));
        this.shadowRadius = 2.2f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/belfry_colossus_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            BelfryColossus animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.0f, heightScale * 1.0f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
