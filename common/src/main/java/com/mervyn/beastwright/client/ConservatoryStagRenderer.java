package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ConservatoryStag;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ConservatoryStagRenderer extends GeoEntityRenderer<ConservatoryStag> {

    private static final String[] LOCATORS = {
            "fetlock_fl", "fetlock_fr", "fetlock_rl", "fetlock_rr",
            "heart_core_focus", "jaw_vent",
            "lantern_l_inner", "lantern_l_outer", "lantern_r_inner", "lantern_r_outer",
            "stomp_center"
    };

    public ConservatoryStagRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("conservatory_stag"));
        withScale(BossScale.of("conservatory_stag"));
        this.shadowRadius = 2.7f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/conservatory_stag_glowmask.png")));
    }
}
