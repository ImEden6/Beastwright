package com.mervyn.beastwright.client;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mervyn.beastwright.Constants;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public abstract class AimedRenderer<T extends Entity & GeoEntity, R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {

    protected static final DataTicket<Float> YAW = DataTicket.create("beastwright_yaw", Float.class);
    protected static final DataTicket<Float> PITCH = DataTicket.create("beastwright_pitch", Float.class);

    protected AimedRenderer(EntityRendererProvider.Context context, String id) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, id)));
    }

    protected static Identifier glowmask(String id) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/" + id + "_glowmask.png");
    }

    protected abstract float yaw(T animatable);

    protected abstract float pitch(T animatable);

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R state, float partialTick) {
        state.addGeckolibData(YAW, yaw(animatable));
        state.addGeckolibData(PITCH, pitch(animatable));
    }

    @Override
    public void preRenderPass(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        pass.poseStack().mulPose(Axis.YP.rotationDegrees(-pass.getGeckolibData(YAW)));
        pass.poseStack().mulPose(Axis.XP.rotationDegrees(pass.getGeckolibData(PITCH)));
    }
}
