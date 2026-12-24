package com.mervyn.beastwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

// Iris only loads the glowing _s map for textures that are exactly SimpleTexture, so this same picture stays dark under shaders
public class UnlitTexture extends SimpleTexture {

    private UnlitTexture(ResourceLocation texture) {
        super(texture);
    }

    public static ResourceLocation of(ResourceLocation texture) {
        ResourceLocation unlit = texture.withPrefix("unlit/");
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (textures.getTexture(unlit, null) == null) {
            textures.register(unlit, new UnlitTexture(texture));
        }
        return unlit;
    }
}
