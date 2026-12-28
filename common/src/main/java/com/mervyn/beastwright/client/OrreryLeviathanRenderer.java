package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class OrreryLeviathanRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<OrreryLeviathan, R> {

    private static final float MODEL_SCALE = 1.3f;

    private static final String[] LOCATORS = {
            "core_focus", "maw_beam", "wingtip_l", "wingtip_r", "tail_tip"
    };

    public OrreryLeviathanRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("orrery_leviathan"));
        this.shadowRadius = 2.6f;
        withScale(MODEL_SCALE);
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/orrery_leviathan_glowmask.png")));
    }
}
