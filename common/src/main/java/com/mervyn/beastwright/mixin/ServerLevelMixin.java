package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mervyn.beastwright.lair.Interiors;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {

    // every level with a sky counts down the one shared weather timer, so the rooms would make weather change twice as fast
    @ModifyExpressionValue(method = "advanceWeatherCycle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object beastwright$followOverworldWeather(Object advances) {
        return ((ServerLevel) (Object) this).dimension().equals(Interiors.LEVEL) ? Boolean.FALSE : advances;
    }
}
