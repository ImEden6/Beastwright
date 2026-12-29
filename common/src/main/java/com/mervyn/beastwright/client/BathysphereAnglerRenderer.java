package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BathysphereAngler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class BathysphereAnglerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<BathysphereAngler, R> {

    private static final String[] LOCATORS = {
            "body", "eye_l", "eye_r", "maw_center", "lure_core", "tail_tip", "prop_exhaust"
    };

    private static final float DEAD_EYES = 0.18f;

    public BathysphereAnglerRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("bathysphere_angler", DEAD_EYES));
        withScale(BossScale.of("bathysphere_angler"));
        this.shadowRadius = 2.4f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/bathysphere_angler_glowmask.png")));
    }
}
