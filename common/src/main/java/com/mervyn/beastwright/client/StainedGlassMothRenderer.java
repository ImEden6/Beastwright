package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class StainedGlassMothRenderer extends GeoEntityRenderer<StainedGlassMoth> {

    private static final String[] LOCATORS = {
            "halo_focus", "head_focus", "lantern_core",
            "wing_tip_l", "hind_tip_l", "wing_tip_r", "hind_tip_r"
    };

    public StainedGlassMothRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("stained_glass_moth", BossModel.DEAD_GLASS));
        withScale(BossScale.of("stained_glass_moth"));
        this.shadowRadius = 1.1f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/stained_glass_moth_glowmask.png")));
    }
}
