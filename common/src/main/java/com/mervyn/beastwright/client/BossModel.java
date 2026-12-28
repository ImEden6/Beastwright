package com.mervyn.beastwright.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class BossModel<T extends LairBoss> extends DefaultedEntityGeoModel<T> {

    public static final DataTicket<Boolean> LIGHTS_OUT = DataTicket.create("beastwright_lights_out", Boolean.class);

    public static final float DEAD_LAMPS = 0.3f;
    public static final float DEAD_GLASS = 0.42f;
    public static final float DEAD_TRIM = 0.6f;

    private final float lampsLeft;
    private final float glassLeft;

    public BossModel(String name) {
        this(name, DEAD_LAMPS);
    }

    public BossModel(String name, float lampsLeft) {
        this(name, lampsLeft, 1.0f);
    }

    public BossModel(String name, float lampsLeft, float glassLeft) {
        super(Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
        this.lampsLeft = lampsLeft;
        this.glassLeft = glassLeft;
    }

    @Override
    public void addAdditionalStateData(T boss, @Nullable Object relatedObject, GeoRenderState state) {
        state.addGeckolibData(LIGHTS_OUT, boss.lightsOut());
    }

    @Override
    public Identifier getTextureResource(GeoRenderState state) {
        Identifier texture = super.getTextureResource(state);
        return state.getOrDefaultGeckolibData(LIGHTS_OUT, false) ? UnlitTexture.of(texture, lampsLeft, glassLeft) : texture;
    }
}
