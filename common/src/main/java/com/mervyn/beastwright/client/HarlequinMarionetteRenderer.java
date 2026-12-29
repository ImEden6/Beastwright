package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HarlequinMarionetteRenderer extends GeoEntityRenderer<HarlequinMarionette> {

    private static final String[] LOCATORS = {
            "eye_head", "eye_shoulder_l", "eye_shoulder_r", "eye_wrist_l", "eye_wrist_r",
            "shear_tip_l", "shear_tip_r", "tether_tip_r"
    };

    public HarlequinMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("harlequin_marionette", BossModel.DEAD_TRIM));
        withScale(BossScale.of("harlequin_marionette"));
        this.shadowRadius = 1.0f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/harlequin_marionette_glowmask.png")));
    }
}
