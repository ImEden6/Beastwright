package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ChandelierMedusaRenderer extends GeoEntityRenderer<ChandelierMedusa> {

    private static final String[] LOCATORS = {
            "crown_tip", "core_center", "finial_core",
            "tip_1", "tip_2", "tip_3", "tip_4", "tip_5", "tip_6"
    };

    private static final float DEAD_TEAL = 0.3f;

    public ChandelierMedusaRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("chandelier_medusa", DEAD_TEAL));
        this.shadowRadius = 1.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/chandelier_medusa_glowmask.png")));
    }
}
