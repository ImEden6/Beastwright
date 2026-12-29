package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BathysphereAngler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BathysphereAnglerRenderer extends GeoEntityRenderer<BathysphereAngler> {

    private static final String[] LOCATORS = {
            "body", "eye_l", "eye_r", "maw_center", "lure_core", "tail_tip", "prop_exhaust"
    };

    private static final float DEAD_EYES = 0.18f;

    public BathysphereAnglerRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("bathysphere_angler", DEAD_EYES));
        withScale(BossScale.of("bathysphere_angler"));
        this.shadowRadius = 2.4f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/bathysphere_angler_glowmask.png")));
    }
}
