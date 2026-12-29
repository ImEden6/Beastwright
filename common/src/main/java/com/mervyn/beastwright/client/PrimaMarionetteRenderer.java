package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.PrimaMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PrimaMarionetteRenderer extends GeoEntityRenderer<PrimaMarionette> {

    private static final String[] LOCATORS = {
            "chest_brooch", "eye_head", "eye_shoulder_l", "eye_shoulder_r",
            "eye_wrist_l", "eye_wrist_r", "garotte_tip", "parasol_center", "rapier_tip"
    };

    public PrimaMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("prima_marionette", BossModel.DEAD_TRIM));
        withScale(BossScale.of("prima_marionette"));
        this.shadowRadius = 1.1f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/prima_marionette_glowmask.png")));
    }
}
