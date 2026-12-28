package com.mervyn.beastwright.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;

public abstract class BossRenderer<T extends LairBoss, R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {

    protected BossRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    @Override
    protected AABB getBoundingBoxForCulling(T boss) {
        return boss.getBoundingBoxForCulling();
    }
}
