package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.PneumaticWyvern;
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
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PneumaticWyvernRenderer extends GeoEntityRenderer<PneumaticWyvern> {

    private static final String[] LOCATORS = {
            "core_vent",
            "exhaust_torso_left", "exhaust_torso_right",
            "foot_impact_left", "foot_impact_right",
            "knuckle_impact_left", "knuckle_impact_right",
            "mouth_blast", "rider_seat", "striker_tip", "tail_ram_tip",
            "thruster_elbow_left", "thruster_elbow_right",
            "valve_vent_left", "valve_vent_right", "valve_vent_tail",
            "wingtip_left", "wingtip_right"
    };

    public PneumaticWyvernRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "pneumatic_wyvern")));
        this.shadowRadius = 2.4f;
        addRenderLayer(new GlowmaskLayer<>(this, ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/pneumatic_wyvern_glowmask.png")));
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            PneumaticWyvern animatable,
            BakedGeoModel model,
            @Nullable MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        model.getBone("saddle").ifPresent(b -> b.setHidden(!animatable.isSaddled()));
    }

    @Override
    public void postRender(
            PoseStack poseStack,
            PneumaticWyvern animatable,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour
    ) {
        super.postRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender) {
            BedrockParticleEngine.updateLocators(animatable, model, LOCATORS);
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
