package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.LighthouseBastion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class LighthouseBastionRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<LighthouseBastion, R> {

    private static final String[] LOCATORS = {
            "anchor_fluke", "beacon_core", "foot_bl", "foot_br", "foot_fl", "foot_fr", "jaw_bite", "lantern_front", "spire_tip"
    };

    public LighthouseBastionRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("lighthouse_bastion", BossModel.DEAD_LAMPS, BossModel.DEAD_GLASS));
        withScale(BossScale.of("lighthouse_bastion"));
        this.shadowRadius = 4.2f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/lighthouse_bastion_glowmask.png")));
    }

    @Override
    public boolean shouldShowName(LighthouseBastion animatable, double distanceToCameraSq) {
        return super.shouldShowName(animatable, distanceToCameraSq) || animatable.hasCustomName() && !Minecraft.getInstance().gui.hud.isHidden()
                && entityRenderDispatcher.crosshairPickEntity instanceof BossPart part && part.boss() == animatable;
    }
}
