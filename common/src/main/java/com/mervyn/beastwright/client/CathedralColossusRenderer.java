package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.CathedralColossus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CathedralColossusRenderer extends GeoEntityRenderer<CathedralColossus> {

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
        this.shadowRadius = 2.2f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/cathedral_colossus_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            CathedralColossus animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * 1.0f, heightScale * 1.0f, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
