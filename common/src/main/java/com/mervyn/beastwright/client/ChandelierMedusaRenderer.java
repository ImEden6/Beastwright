package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;

public class ChandelierMedusaRenderer<R extends LivingEntityRenderState & GeoRenderState> extends BossRenderer<ChandelierMedusa, R> {

    private static final DataTicket<Boolean> TAMED = DataTicket.create("beastwright_tamed", Boolean.class);

    private static final String[] LOCATORS = {
            "crown_tip", "core_center", "finial_core",
            "tip_1", "tip_2", "tip_3", "tip_4", "tip_5", "tip_6"
    };

    public ChandelierMedusaRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel<>("chandelier_medusa"));
        withScale(BossScale.of("chandelier_medusa"));
        this.shadowRadius = 1.6f;
        withRenderLayer(new LocatorLayer<>(this, LOCATORS));
        withRenderLayer(new GlowmaskLayer<>(this, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/chandelier_medusa_glowmask.png")));
    }

    @Override
    public void addRenderData(ChandelierMedusa medusa, @Nullable Void relatedObject, R state, float partialTick) {
        state.addGeckolibData(TAMED, medusa.tamed());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
        if (!pass.getGeckolibData(TAMED)) {
            snapshots.ifPresent("ladder", bone -> bone.skipRender(true).skipChildrenRender(true));
        }
    }
}
