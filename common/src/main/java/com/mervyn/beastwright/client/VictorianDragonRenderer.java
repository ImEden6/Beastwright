package com.mervyn.beastwright.client;

import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.VictorianDragon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class VictorianDragonRenderer<R extends LivingEntityRenderState & GeoRenderState> extends LairMountRenderer<VictorianDragon, R> {

    private static final String[] LOCATORS = {
            "breath_origin",
            "nostril_left", "nostril_right",
            "smokestack_left_front", "smokestack_left_mid", "smokestack_left_rear",
            "smokestack_right_front", "smokestack_right_mid", "smokestack_right_rear",
            "tail_thruster",
            "rider_seat"
    };

    public VictorianDragonRenderer(EntityRendererProvider.Context context) {
        super(context, "victorian_dragon", BossModel.DEAD_LAMPS, 3.2f, LOCATORS);
    }
}
