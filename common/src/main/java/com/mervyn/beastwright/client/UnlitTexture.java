package com.mervyn.beastwright.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

// Iris only loads the glowing _s map for textures that are exactly SimpleTexture, so this same picture stays dark under shaders
public class UnlitTexture extends SimpleTexture {

    private static final int OPAQUE = 255;
    private static final Set<Identifier> LOADED = new HashSet<>();
    private final float lampsLeft;
    private final float glassLeft;

    private UnlitTexture(Identifier texture, float lampsLeft, float glassLeft) {
        super(texture);
        this.lampsLeft = lampsLeft;
        this.glassLeft = glassLeft;
    }

    public static Identifier of(Identifier texture, float lampsLeft, float glassLeft) {
        Identifier unlit = texture.withPrefix("unlit/");
        if (LOADED.add(unlit)) {
            Minecraft.getInstance().getTextureManager().registerAndLoad(unlit, new UnlitTexture(texture, lampsLeft, glassLeft));
        }
        return unlit;
    }

    @Override
    public TextureContents loadContents(ResourceManager resources) throws IOException {
        TextureContents contents = super.loadContents(resources);
        try (TextureContents glow = TextureContents.load(resources, resourceId().withPath(path -> path.replace(".png", "_glowmask.png")))) {
            NativeImage skin = contents.image();
            NativeImage lamps = glow.image();
            for (int x = 0; x < skin.getWidth(); x++) {
                for (int y = 0; y < skin.getHeight(); y++) {
                    int lamp = lamps.getPixel(x * lamps.getWidth() / skin.getWidth(), y * lamps.getHeight() / skin.getHeight());
                    int old = skin.getPixel(x, y);
                    float left = ARGB.alpha(lamp) > 0 ? lampsLeft : ARGB.alpha(old) < OPAQUE ? glassLeft : 1.0f;
                    skin.setPixel(x, y, ARGB.color(ARGB.alpha(old), (int) (ARGB.red(old) * left), (int) (ARGB.green(old) * left), (int) (ARGB.blue(old) * left)));
                }
            }
            return contents;
        } catch (IOException e) {
            contents.close();
            throw e;
        }
    }
}
