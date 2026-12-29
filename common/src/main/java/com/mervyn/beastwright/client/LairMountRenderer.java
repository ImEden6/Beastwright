package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairMount;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public abstract class LairMountRenderer<T extends LairMount> extends GeoEntityRenderer<T> {

    protected LairMountRenderer(EntityRendererProvider.Context context, String name, float lampsLeft, float shadow, String... locators) {
        super(context, new BossModel<>(name, lampsLeft));
        withScale(BossScale.of(name));
        this.shadowRadius = shadow;
        addRenderLayer(new LocatorLayer<>(this, locators));
        addRenderLayer(new GlowmaskLayer<>(this, new ResourceLocation(Constants.MOD_ID, "textures/entity/" + name + "_glowmask.png")));
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            T animatable,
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
        model.getBone("saddle").ifPresent(b -> b.setHidden(!animatable.isSaddled()));
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            T animatable,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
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
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            animatable.setFreeLook(!Minecraft.getInstance().options.getCameraType().isFirstPerson());
            model.getBone("rider_seat").ifPresent(bone -> {
                Vector3d at = bone.getLocalPosition();
                if (at.y > 1.0) {
                    float yaw = Mth.rotLerp(partialTick, animatable.yBodyRotO, animatable.yBodyRot);
                    animatable.setRenderedSeat(new Vec3(at.x, at.y, at.z).yRot(yaw * Mth.DEG_TO_RAD));
                }
            });
        }
    }
}
