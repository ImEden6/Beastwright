package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.CathedralColossus;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class CathedralColossusRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<CathedralColossus, R> {

    private static final String[] LOCATORS = {
            "claw_organ_blast",
            "nave_slam_center",
            "organ_mouth_center",
            "organ_mouth_left",
            "organ_mouth_right",
            "rose_window_focus",
            "thurible_core"
    };

    public CathedralColossusRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("cathedral_colossus", BossModel.DEAD_GLASS));
        withScale(BossScale.of("cathedral_colossus"));
        this.shadowRadius = 2.2f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/cathedral_colossus_glowmask.png")));
    }
}
