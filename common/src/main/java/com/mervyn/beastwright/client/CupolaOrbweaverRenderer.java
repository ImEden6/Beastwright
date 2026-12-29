package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CupolaOrbweaverRenderer extends GeoEntityRenderer<CupolaOrbweaver> {

    private static final String[] LOCATORS = {
            "visor_focus",
            "dome_focus",
            "dome_spire",
            "plumb_core",
            "tip_l1",
            "tip_l2",
            "tip_l3",
            "tip_l4",
            "tip_r1",
            "tip_r2",
            "tip_r3",
            "tip_r4"
    };

    public CupolaOrbweaverRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("cupola_orbweaver"));
        withScale(BossScale.of("cupola_orbweaver"));
        this.shadowRadius = 2.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/cupola_orbweaver_glowmask.png")));
    }
}
