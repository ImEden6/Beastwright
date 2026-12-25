package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class BossModel<T extends LairBoss> extends DefaultedEntityGeoModel<T> {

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
        super(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name));
        this.lampsLeft = lampsLeft;
        this.glassLeft = glassLeft;
    }

    @Override
    public ResourceLocation getTextureResource(T boss) {
        ResourceLocation texture = super.getTextureResource(boss);
        return boss.lightsOut() ? UnlitTexture.of(texture, lampsLeft, glassLeft) : texture;
    }
}
