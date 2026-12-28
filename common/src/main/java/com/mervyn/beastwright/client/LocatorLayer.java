package com.mervyn.beastwright.client;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.BiConsumer;

public class LocatorLayer<T extends Entity & GeoAnimatable, R extends GeoRenderState> extends GeoRenderLayer<T, Void, R> {

    private static final DataTicket<Integer> ENTITY_ID = DataTicket.create("beastwright_entity_id", Integer.class);
    private static final DataTicket<Integer> TICK_COUNT = DataTicket.create("beastwright_tick_count", Integer.class);

    private final String[] locators;

    public LocatorLayer(GeoRenderer<T, Void, R> renderer, String... locators) {
        super(renderer);
        this.locators = locators;
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R state, float partialTick) {
        state.addGeckolibData(ENTITY_ID, animatable.getId());
        state.addGeckolibData(TICK_COUNT, animatable.tickCount);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
        int entityId = pass.getGeckolibData(ENTITY_ID);
        int tick = pass.getGeckolibData(TICK_COUNT);
        Vec3 origin = pass.getGeckolibData(DataTickets.POSITION);
        for (String name : locators) {
            pass.model().getBone(name).ifPresent(found -> consumer.accept(found, (info, bone, tasks) -> {
                Matrix4f local = localMatrix(info);
                BedrockParticleEngine.updateLocator(entityId, name, origin.add(new Vec3(local.getTranslation(new Vector3f()))), local.getUnnormalizedRotation(new Quaternionf()), tick);
            }));
        }
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        BedrockParticleEngine.locatorsReady(pass.getGeckolibData(ENTITY_ID));
    }

    static Matrix4f localMatrix(RenderPassInfo<?> pass) {
        return new Matrix4f(pass.getPreRenderMatrixState()).invert().mul(pass.poseStack().last().pose());
    }
}
