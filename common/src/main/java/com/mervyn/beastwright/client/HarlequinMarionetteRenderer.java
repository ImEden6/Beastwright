package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HarlequinMarionetteRenderer extends GeoEntityRenderer<HarlequinMarionette> {

    private static final String[] LOCATORS = {
            "eye_head", "eye_shoulder_l", "eye_shoulder_r", "eye_wrist_l", "eye_wrist_r",
            "shear_tip_l", "shear_tip_r", "tether_tip_r"
    };

    public HarlequinMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("harlequin_marionette", BossModel.DEAD_TRIM));
        this.shadowRadius = 1.0f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/harlequin_marionette_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            HarlequinMarionette animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.8f, heightScale * 1.8f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
