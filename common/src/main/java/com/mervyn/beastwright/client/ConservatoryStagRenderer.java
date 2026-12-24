package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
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
        this.shadowRadius = 1.5f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/conservatory_stag_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            ConservatoryStag animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.0f, heightScale * 1.0f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
