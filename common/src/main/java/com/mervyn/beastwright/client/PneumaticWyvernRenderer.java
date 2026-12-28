package com.mervyn.beastwright.client;

import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class PneumaticWyvernRenderer<R extends LivingEntityRenderState & GeoRenderState> extends LairMountRenderer<PneumaticWyvern, R> {

    private static final String[] LOCATORS = {
            "core_vent",
            "exhaust_torso_left", "exhaust_torso_right",
            "foot_impact_left", "foot_impact_right",
            "knuckle_impact_left", "knuckle_impact_right",
            "mouth_blast", "pump_steam_left", "pump_steam_right", "rider_seat", "striker_tip", "tail_ram_tip",
            "thruster_elbow_left", "thruster_elbow_right",
            "valve_vent_left", "valve_vent_right", "valve_vent_tail",
            "wingtip_left", "wingtip_right"
    };

    public PneumaticWyvernRenderer(EntityRendererProvider.Context context) {
        super(context, "pneumatic_wyvern", BossModel.DEAD_TRIM, 2.4f, LOCATORS);
    }
}
