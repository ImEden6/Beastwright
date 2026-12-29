package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mervyn.beastwright.client.BossMusic;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public class MusicManagerMixin {

    @Shadow
    private @Nullable SoundInstance currentMusic;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getMusicVolume()F"))
    private float beastwright$fadeForBoss(float volume) {
        return BossMusic.playing() ? 0.0f : volume;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void beastwright$waitForBoss(CallbackInfo ci) {
        if (currentMusic == null && BossMusic.playing()) {
            ci.cancel();
        }
    }
}
