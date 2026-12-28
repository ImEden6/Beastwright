package com.mervyn.beastwright.client;

import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.KintsugiKilnShard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;

public class KintsugiKilnShardRenderer<R extends EntityRenderState & GeoRenderState> extends AimedRenderer<KintsugiKilnShard, R> {

    public KintsugiKilnShardRenderer(EntityRendererProvider.Context context) {
        super(context, "kintsugi_kiln_shard");
        withRenderLayer(new GlowmaskLayer<>(this, glowmask("kintsugi_kiln_shard")));
    }

    @Override
    protected AABB getBoundingBoxForCulling(KintsugiKilnShard animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    protected float yaw(KintsugiKilnShard animatable) {
        return animatable.shardYaw();
    }

    @Override
    protected float pitch(KintsugiKilnShard animatable) {
        return animatable.shardPitch();
    }
}
