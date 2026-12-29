package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ColossusMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ColossusMarionetteRenderer extends GeoEntityRenderer<ColossusMarionette> {

    private static final String[] LOCATORS = {
            "cross_pommel", "grip_left", "cross_hub", "cross_tip_l", "cross_tip_r"
    };

    public ColossusMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("colossus_marionette"));
        withScale(BossScale.of("colossus_marionette"));
        this.shadowRadius = 1.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/colossus_marionette_glowmask.png")));
    }
}
