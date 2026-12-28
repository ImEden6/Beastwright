package com.mervyn.beastwright.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.OrreryNovaRing;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class OrreryNovaRingRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<OrreryNovaRing, R> {

    public OrreryNovaRingRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "orrery_nova_ring")));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/orrery_nova_ring_glowmask.png")));
    }

    @Override
    protected AABB getBoundingBoxForCulling(OrreryNovaRing animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }
}
