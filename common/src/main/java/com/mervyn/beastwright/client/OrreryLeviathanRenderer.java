package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class OrreryLeviathanRenderer extends GeoEntityRenderer<OrreryLeviathan> {

    private static final float MODEL_SCALE = 1.3f;

    private static final String[] LOCATORS = {
            "core_focus", "maw_beam", "wingtip_l", "wingtip_r", "tail_tip"
    };

    public OrreryLeviathanRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("orrery_leviathan"));
        this.shadowRadius = 2.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/orrery_leviathan_glowmask.png")));
    }

    @Override
    public void scaleModelForRender(
            float widthScale,
            float heightScale,
            PoseStack poseStack,
            OrreryLeviathan animatable,
            BakedGeoModel model,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        super.scaleModelForRender(widthScale * MODEL_SCALE, heightScale * MODEL_SCALE, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }
}
