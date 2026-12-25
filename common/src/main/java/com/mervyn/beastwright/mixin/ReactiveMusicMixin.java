package com.mervyn.beastwright.mixin;

import circuitlord.reactivemusic.entries.RMRuntimeEntry;
import com.mervyn.beastwright.client.BossMusic;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Pseudo
@Mixin(targets = "circuitlord.reactivemusic.ReactiveMusic", remap = false)
public class ReactiveMusicMixin {

    @Unique
    private static final int beastwright$FADE_BOOST = 4;
    @Unique
    private static final Map<BossMusic.Theme, RMRuntimeEntry> beastwright$ENTRIES = new HashMap<>();

    @Shadow
    static String currentSong;
    @Shadow
    static int fadeOutTicks;
    @Shadow
    static boolean queuedToPlayMusic;

    @Inject(method = "getValidEntries", at = @At("RETURN"))
    private static void beastwright$bossFight(CallbackInfoReturnable<List<RMRuntimeEntry>> cir) {
        BossMusic.Theme theme = BossMusic.INSTANCE.playing();
        if (theme == null) {
            return;
        }
        RMRuntimeEntry entry = beastwright$ENTRIES.computeIfAbsent(theme, ReactiveMusicMixin::beastwright$entry);
        cir.getReturnValue().addFirst(entry);
        if (currentSong == null) {
            queuedToPlayMusic = true;
        } else if (!entry.songs.contains(currentSong)) {
            fadeOutTicks += beastwright$FADE_BOOST;
        }
    }

    @Unique
    private static RMRuntimeEntry beastwright$entry(BossMusic.Theme theme) {
        RMRuntimeEntry entry = new RMRuntimeEntry();
        entry.eventString = "beastwright_boss";
        entry.songs = theme.tracks().stream().map(ResourceLocation::toString).toList();
        entry.forceStopMusicOnValid = true;
        entry.forceStopMusicOnInvalid = true;
        return entry;
    }
}
