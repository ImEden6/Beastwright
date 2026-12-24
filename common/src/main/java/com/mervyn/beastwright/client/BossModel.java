package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class BossModel<T extends LairBoss> extends DefaultedEntityGeoModel<T> {

    public BossModel(String name) {
        super(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name));
    }

    @Override
    public ResourceLocation getTextureResource(T boss) {
        ResourceLocation texture = super.getTextureResource(boss);
        return boss.lightsOut() ? UnlitTexture.of(texture) : texture;
    }
}
