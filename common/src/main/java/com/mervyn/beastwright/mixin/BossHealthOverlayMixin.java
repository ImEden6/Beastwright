package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.mervyn.beastwright.client.BossBars;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> beastwright$onlyFights(Collection<LerpingBossEvent> bars) {
        return bars.stream().filter(BossBars::shows).toList();
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/BossHealthOverlay;extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V"))
    private void beastwright$drawBar(BossHealthOverlay overlay, GuiGraphicsExtractor graphics, int x, int y, BossEvent bar, Operation<Void> vanilla, @Share("ours") LocalBooleanRef ours, @Local(ordinal = 1) LocalIntRef next, @Local(ordinal = 3) LocalIntRef titleFrom) {
        ours.set(BossBars.draw(graphics, bar, x, y));
        if (ours.get()) {
            next.set(next.get() + BossBars.GAP);
            titleFrom.set(titleFrom.get() + BossBars.GAP);
        } else {
            vanilla.call(overlay, graphics, x, y, bar);
        }
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", shift = At.Shift.AFTER))
    private void beastwright$makeRoom(GuiGraphicsExtractor graphics, CallbackInfo ci, @Share("ours") LocalBooleanRef ours, @Local(ordinal = 1) LocalIntRef next) {
        if (ours.get()) {
            next.set(next.get() + BossBars.EXTRA_STEP);
        }
    }
}
