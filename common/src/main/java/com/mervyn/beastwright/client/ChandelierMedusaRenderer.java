package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ChandelierMedusaRenderer extends GeoEntityRenderer<ChandelierMedusa> {

    private static final String[] LOCATORS = {
            "crown_tip", "core_center", "finial_core",
            "tip_1", "tip_2", "tip_3", "tip_4", "tip_5", "tip_6"
    };

    public ChandelierMedusaRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("chandelier_medusa"));
        withScale(BossScale.of("chandelier_medusa"));
        this.shadowRadius = 1.6f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, new ResourceLocation(Constants.MOD_ID, "textures/entity/chandelier_medusa_glowmask.png")));
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            ChandelierMedusa animatable,
            BakedGeoModel model,
            @Nullable MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        model.getBone("ladder").ifPresent(b -> b.setHidden(!animatable.tamed()));
    }
}
