package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LighthouseBastionRenderer extends GeoEntityRenderer<LighthouseBastion> {

    private static final String[] LOCATORS = {
            "anchor_fluke", "beacon_core", "foot_bl", "foot_br", "foot_fl", "foot_fr", "jaw_bite", "lantern_front", "spire_tip"
    };

    private static final Vec3 NAME_TAG = new Vec3(0.0, 0.0, -0.56);

    public LighthouseBastionRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("lighthouse_bastion", BossModel.DEAD_LAMPS, BossModel.DEAD_GLASS));
        withScale(BossScale.of("lighthouse_bastion"));
        this.shadowRadius = 4.2f;
        addRenderLayer(new LocatorLayer<>(this, LOCATORS));
        addRenderLayer(new GlowmaskLayer<>(this, new ResourceLocation(Constants.MOD_ID, "textures/entity/lighthouse_bastion_glowmask.png")));
    }

    @Override
    public boolean shouldShowName(LighthouseBastion animatable) {
        return super.shouldShowName(animatable) || animatable.hasCustomName() && Minecraft.renderNames()
                && entityRenderDispatcher.crosshairPickEntity instanceof BossPart part && part.boss() == animatable;
    }

    @Override
    protected void renderNameTag(LighthouseBastion animatable, Component name, PoseStack poseStack, MultiBufferSource buffers, int light) {
        Vec3 behind = NAME_TAG.yRot(-animatable.getViewYRot(Minecraft.getInstance().getFrameTime()) * Mth.DEG_TO_RAD);
        poseStack.pushPose();
        poseStack.translate(behind.x, behind.y, behind.z);
        super.renderNameTag(animatable, name, poseStack, buffers, light);
        poseStack.popPose();
    }
}
