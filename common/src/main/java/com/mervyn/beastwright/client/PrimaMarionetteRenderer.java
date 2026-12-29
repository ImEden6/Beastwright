package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.PrimaMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class PrimaMarionetteRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<PrimaMarionette, R> {

    private static final String[] LOCATORS = {
            "chest_brooch", "eye_head", "eye_shoulder_l", "eye_shoulder_r",
            "eye_wrist_l", "eye_wrist_r", "garotte_tip", "parasol_center", "rapier_tip"
    };

    public PrimaMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("prima_marionette", BossModel.DEAD_TRIM));
        withScale(BossScale.of("prima_marionette"));
        this.shadowRadius = 1.1f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/prima_marionette_glowmask.png")));
    }
}
