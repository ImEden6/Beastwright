package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ColossusMarionette;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ColossusMarionetteRenderer extends GeoEntityRenderer<ColossusMarionette> {

    private static final String[] LOCATORS = {
            "cross_pommel", "grip_left", "cross_hub", "cross_tip_l", "cross_tip_r"
    };

    public ColossusMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("colossus_marionette"));
        this.shadowRadius = 1.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/colossus_marionette_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            ColossusMarionette animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 2.0f, heightScale * 2.0f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
