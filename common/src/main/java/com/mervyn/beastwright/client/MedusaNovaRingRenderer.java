package com.mervyn.beastwright.client;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.MedusaNovaRing;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class MedusaNovaRingRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<MedusaNovaRing, R> {

    public MedusaNovaRingRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "medusa_nova_ring")));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/medusa_nova_ring_glowmask.png")));
    }

    @Override
    protected AABB getBoundingBoxForCulling(MedusaNovaRing animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }
}
