package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class CupolaOrbweaverRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<CupolaOrbweaver, R> {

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
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/cupola_orbweaver_glowmask.png")));
    }
}
