package com.mervyn.beastwright.mixin;

import com.mervyn.beastwright.client.LairMapIcons;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {

    @Inject(method = "renderMap", at = @At("HEAD"))
    private void beastwright$seeMap(PoseStack poses, MultiBufferSource buffers, int light, ItemStack map, CallbackInfo ci) {
        LairMapIcons.seen(map);
    }
}
