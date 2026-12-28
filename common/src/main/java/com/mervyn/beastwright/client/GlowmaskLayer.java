package com.mervyn.beastwright.client;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

public class GlowmaskLayer<T extends GeoAnimatable, R extends GeoRenderState> extends GeoRenderLayer<T, Void, R> {

    private final Identifier glowTexture;

    public GlowmaskLayer(GeoRenderer<T, Void, R> renderer, Identifier glowTexture) {
        super(renderer);
        this.glowTexture = glowTexture;
    }

    @Override
    protected Identifier getTextureResource(R state) {
        return glowTexture;
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        if (!pass.getOrDefaultGeckolibData(BossModel.LIGHTS_OUT, false)) {
            submitGlow(pass, tasks.order(1), BWRenderTypes.glow(getTextureResource(pass.renderState())));
        }
    }

    protected void submitGlow(RenderPassInfo<R> pass, OrderedSubmitNodeCollector tasks, RenderType glowType) {
        tasks.submitCustomGeometry(pass.poseStack(), glowType, (pose, buffer) -> {
            PoseStack poses = pass.poseStack();
            poses.pushPose();
            poses.last().set(pose);
            pass.renderPosed(() -> pass.model().render(pass, buffer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF));
            poses.popPose();
        });
    }
}
