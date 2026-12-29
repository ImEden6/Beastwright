package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mervyn.beastwright.client.BossMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.sounds.SoundSource;
import org.apache.commons.lang3.ArrayUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundOptionsScreen.class)
public class SoundOptionsScreenMixin {

    @ModifyReturnValue(method = "getAllSoundOptionsExceptMaster", at = @At("RETURN"))
    private OptionInstance<?>[] beastwright$bossMusic(OptionInstance<?>[] sliders) {
        OptionInstance<?> music = Minecraft.getInstance().options.getSoundSourceOptionInstance(SoundSource.MUSIC);
        return ArrayUtils.insert(ArrayUtils.indexOf(sliders, music) + 1, sliders, BossMusic.VOLUME);
    }
}
