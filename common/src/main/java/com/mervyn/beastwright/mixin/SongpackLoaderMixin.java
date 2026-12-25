package com.mervyn.beastwright.mixin;

import circuitlord.reactivemusic.MusicPackResource;
import com.mervyn.beastwright.client.BossMusic;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

@Pseudo
@Mixin(targets = "circuitlord.reactivemusic.RMSongpackLoader", remap = false)
public class SongpackLoaderMixin {

    @Inject(method = "getInputStream", at = @At("HEAD"), cancellable = true)
    private static void beastwright$bossTrack(Path dirPath, String fileName, boolean embedded, CallbackInfoReturnable<MusicPackResource> cir) throws IOException {
        Optional<ResourceLocation> track = BossMusic.track(fileName);
        if (track.isEmpty()) {
            return;
        }
        MusicPackResource resource = new MusicPackResource();
        resource.inputStream = BossMusic.open(track.get());
        cir.setReturnValue(resource);
    }
}
