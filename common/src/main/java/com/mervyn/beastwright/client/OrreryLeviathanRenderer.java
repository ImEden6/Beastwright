package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class OrreryLeviathanRenderer extends GeoEntityRenderer<OrreryLeviathan> {

    private static final String[] LOCATORS = {
            "core_focus", "maw_beam", "wingtip_l", "wingtip_r", "tail_tip"
    };

    public OrreryLeviathanRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("orrery_leviathan"));
        withScale(BossScale.of("orrery_leviathan"));
        this.shadowRadius = 2.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/orrery_leviathan_glowmask.png")));
    }
}
