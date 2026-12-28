package com.mervyn.beastwright.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class PneumaticAirLanceRenderer<R extends EntityRenderState & GeoRenderState> extends AimedRenderer<PneumaticAirLance, R> {

    private static final DataTicket<Float> STRETCH = DataTicket.create("beastwright_stretch", Float.class);

    private static final String[] LOCATORS = {
            "lance_core", "mach_ring_1", "mach_ring_2", "mach_ring_3"
    };

    public PneumaticAirLanceRenderer(EntityRendererProvider.Context context) {
        super(context, "pneumatic_air_lance");
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, glowmask("pneumatic_air_lance")));
    }

    @Override
    protected AABB getBoundingBoxForCulling(PneumaticAirLance animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    protected float yaw(PneumaticAirLance animatable) {
        return animatable.beamYaw();
    }

    @Override
    protected float pitch(PneumaticAirLance animatable) {
        return animatable.beamPitch();
    }

    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    @Override
    public void addRenderData(PneumaticAirLance animatable, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(animatable, relatedObject, state, partialTick);
        state.addGeckolibData(STRETCH, Math.max(0.1f, animatable.length() / 14.0f));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
        snapshots.ifPresent("root", bone -> bone.setScaleZ(pass.getGeckolibData(STRETCH)));
    }
}
