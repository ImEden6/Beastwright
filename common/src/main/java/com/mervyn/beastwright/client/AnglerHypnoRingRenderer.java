package com.mervyn.beastwright.client;

import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.AnglerHypnoRing;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class AnglerHypnoRingRenderer<R extends EntityRenderState & GeoRenderState> extends AimedRenderer<AnglerHypnoRing, R> {

    public AnglerHypnoRingRenderer(EntityRendererProvider.Context context) {
        super(context, "angler_hypno_ring");
        withRenderLayer(new GlowmaskLayer<>(this, glowmask("angler_hypno_ring")));
    }

    @Override
    protected AABB getBoundingBoxForCulling(AnglerHypnoRing animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    protected float yaw(AnglerHypnoRing animatable) {
        return animatable.ringYaw();
    }

    @Override
    protected float pitch(AnglerHypnoRing animatable) {
        return animatable.ringPitch();
    }

    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }
}
