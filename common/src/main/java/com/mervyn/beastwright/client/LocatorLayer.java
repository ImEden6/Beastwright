package com.mervyn.beastwright.client;

import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

// Has to be added before the glowmask, drawing the glow overwrites the bone positions and leaves the renderer's scale out
public class LocatorLayer<T extends Entity & GeoAnimatable> extends GeoRenderLayer<T> {

    private final String[] locators;

    public LocatorLayer(GeoRenderer<T> renderer, String... locators) {
        super(renderer);
        this.locators = locators;
    }

    @Override
    public void render(
            PoseStack poseStack,
            T animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        BedrockParticleEngine.updateLocators(animatable, bakedModel, locators);
    }
}
