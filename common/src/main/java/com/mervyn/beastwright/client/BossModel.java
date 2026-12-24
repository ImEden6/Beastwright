package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class BossModel<T extends LairBoss> extends DefaultedEntityGeoModel<T> {

    private final float lampsLeft;

    public BossModel(String name) {
        this(name, 1.0f);
    }

    public BossModel(String name, float lampsLeft) {
        super(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name));
        this.lampsLeft = lampsLeft;
    }

    @Override
    public ResourceLocation getTextureResource(T boss) {
        ResourceLocation texture = super.getTextureResource(boss);
        return boss.lightsOut() ? UnlitTexture.of(texture, lampsLeft) : texture;
    }
}
