package com.mervyn.beastwright.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;

import java.io.IOException;

// Iris only loads the glowing _s map for textures that are exactly SimpleTexture, so this same picture stays dark under shaders
public class UnlitTexture extends SimpleTexture {

    private static final int OPAQUE = 255;
    private final float lampsLeft;
    private final float glassLeft;

    private UnlitTexture(ResourceLocation texture, float lampsLeft, float glassLeft) {
        super(texture);
        this.lampsLeft = lampsLeft;
        this.glassLeft = glassLeft;
    }

    public static ResourceLocation of(ResourceLocation texture, float lampsLeft, float glassLeft) {
        ResourceLocation unlit = texture.withPrefix("unlit/");
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (textures.getTexture(unlit, null) == null) {
            textures.register(unlit, new UnlitTexture(texture, lampsLeft, glassLeft));
        }
        return unlit;
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager resources) {
        TextureImage image = super.getTextureImage(resources);
        try (TextureImage glow = TextureImage.load(resources, location.withPath(path -> path.replace(".png", "_glowmask.png")))) {
            NativeImage skin = image.getImage();
            NativeImage lamps = glow.getImage();
            for (int x = 0; x < skin.getWidth(); x++) {
                for (int y = 0; y < skin.getHeight(); y++) {
                    int lamp = lamps.getPixelRGBA(x * lamps.getWidth() / skin.getWidth(), y * lamps.getHeight() / skin.getHeight());
                    int old = skin.getPixelRGBA(x, y);
                    float left = FastColor.ABGR32.alpha(lamp) > 0 ? lampsLeft : FastColor.ABGR32.alpha(old) < OPAQUE ? glassLeft : 1.0f;
                    skin.setPixelRGBA(x, y, FastColor.ABGR32.color(FastColor.ABGR32.alpha(old), (int) (FastColor.ABGR32.blue(old) * left), (int) (FastColor.ABGR32.green(old) * left), (int) (FastColor.ABGR32.red(old) * left)));
                }
            }
            return image;
        } catch (IOException e) {
            image.close();
            return new TextureImage(e);
        }
    }
}
