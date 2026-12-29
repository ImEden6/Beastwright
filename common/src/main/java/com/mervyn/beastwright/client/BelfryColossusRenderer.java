package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BelfryColossus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class BelfryColossusRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<BelfryColossus, R> {

    private static final String[] LOCATORS = {
            "bell_mouth", "crusher_impact", "grapple_tip", "shell_slam_center",
            "spire_rafter_top", "window_beam_front", "window_beam_side"
    };

    public BelfryColossusRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("belfry_colossus"));
        withScale(BossScale.of("belfry_colossus"));
        this.shadowRadius = 2.2f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/belfry_colossus_glowmask.png")));
    }
}
