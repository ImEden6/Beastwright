package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class StainedGlassMothRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<StainedGlassMoth, R> {

    private static final String[] LOCATORS = {
            "halo_focus", "head_focus", "lantern_core",
            "wing_tip_l", "hind_tip_l", "wing_tip_r", "hind_tip_r"
    };

    public StainedGlassMothRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("stained_glass_moth", BossModel.DEAD_GLASS));
        withScale(BossScale.of("stained_glass_moth"));
        this.shadowRadius = 1.1f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/stained_glass_moth_glowmask.png")));
    }
}
