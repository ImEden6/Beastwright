package com.mervyn.beastwright.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.common.reflect.TypeToken;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairMount;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.function.Consumer;

public abstract class LairMountRenderer<T extends LairMount, R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<T, R> {

    private static final DataTicket<Boolean> SADDLED = DataTicket.create("beastwright_saddled", Boolean.class);
    private static final DataTicket<Consumer<Vec3>> SEAT = DataTicket.create("beastwright_seat", new TypeToken<Consumer<Vec3>>() {});

    protected LairMountRenderer(EntityRendererProvider.Context context, String name, float lampsLeft, float shadow, String... locators) {
        super(context, new BossModel<>(name, lampsLeft));
        withScale(BossScale.of(name));
        this.shadowRadius = shadow;
        withRenderLayer(new LocatorLayer<>(this, locators));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/" + name + "_glowmask.png")));
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R state, float partialTick) {
        animatable.setFreeLook(!Minecraft.getInstance().options.getCameraType().isFirstPerson());
        state.addGeckolibData(SADDLED, animatable.isSaddled());
        state.addGeckolibData(SEAT, animatable::setRenderedSeat);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
        if (!pass.getGeckolibData(SADDLED)) {
            snapshots.ifPresent("saddle", bone -> bone.skipRender(true).skipChildrenRender(true));
        }
    }

    @Override
    public void preRenderPass(RenderPassInfo<R> pass, SubmitNodeCollector renderTasks) {
        pass.model().getBone("rider_seat").ifPresent(seat -> pass.addPerBoneRender(seat, (info, bone, tasks) -> {
            Vector3f at = LocatorLayer.localMatrix(info).getTranslation(new Vector3f());
            if (at.y > 1.0f) {
                info.getGeckolibData(SEAT).accept(new Vec3(at).yRot(info.renderState().bodyRot * Mth.DEG_TO_RAD));
            }
        }));
    }
}
