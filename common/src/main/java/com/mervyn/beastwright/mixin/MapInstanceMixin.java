package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mervyn.beastwright.client.LairMapIcons;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.MapRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "net.minecraft.client.gui.MapRenderer$MapInstance")
public class MapInstanceMixin {

    @Unique
    private int beastwright$id;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void beastwright$keepId(MapRenderer renderer, int id, MapItemSavedData data, CallbackInfo ci) {
        beastwright$id = id;
    }

    @ModifyExpressionValue(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;getDecorations()Ljava/lang/Iterable;"))
    private Iterable<MapDecoration> beastwright$takeLairs(Iterable<MapDecoration> decorations, @Share("lairs") LocalRef<List<MapDecoration>> lairs, @Share("others") LocalRef<List<MapDecoration>> others) {
        lairs.set(new ArrayList<>());
        others.set(new ArrayList<>());
        for (MapDecoration decoration : decorations) {
            (LairMapIcons.replaces(beastwright$id, decoration) ? lairs : others).get().add(decoration);
        }
        return others.get();
    }

    @Inject(method = "draw", at = @At("TAIL"))
    private void beastwright$drawLairs(PoseStack poses, MultiBufferSource buffers, boolean active, int light, CallbackInfo ci, @Share("lairs") LocalRef<List<MapDecoration>> lairs, @Share("others") LocalRef<List<MapDecoration>> others) {
        if (lairs.get() == null) {
            return;
        }
        int depth = others.get().size();
        for (MapDecoration lair : lairs.get()) {
            LairMapIcons.draw(beastwright$id, lair, depth++, poses, buffers, light);
        }
    }
}
