package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class HarlequinMarionetteRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<HarlequinMarionette, R> {

    private static final String[] LOCATORS = {
            "eye_head", "eye_shoulder_l", "eye_shoulder_r", "eye_wrist_l", "eye_wrist_r",
            "shear_tip_l", "shear_tip_r", "tether_tip_r"
    };

    public HarlequinMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("harlequin_marionette", BossModel.DEAD_TRIM));
        withScale(BossScale.of("harlequin_marionette"));
        this.shadowRadius = 1.0f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/harlequin_marionette_glowmask.png")));
    }
}
