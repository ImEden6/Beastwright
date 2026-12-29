package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ColossusMarionette;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class ColossusMarionetteRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<ColossusMarionette, R> {

    private static final String[] LOCATORS = {
            "cross_pommel", "grip_left", "cross_hub", "cross_tip_l", "cross_tip_r"
    };

    public ColossusMarionetteRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("colossus_marionette"));
        withScale(BossScale.of("colossus_marionette"));
        this.shadowRadius = 1.6f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/colossus_marionette_glowmask.png")));
    }
}
