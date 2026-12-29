package com.mervyn.beastwright.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mervyn.beastwright.client.BossMusic;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(Options.class)
public class OptionsMixin {

    @Shadow
    @Final
    private OptionInstance<?> musicFrequency;

    @WrapOperation(method = "processOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options$FieldAccess;process(Ljava/lang/String;Lnet/minecraft/client/OptionInstance;)V"))
    private void beastwright$bossMusic(@Coerce Object access, String name, OptionInstance<?> option, Operation<Void> process) {
        process.call(access, name, option);
        if (option == musicFrequency) {
            process.call(access, BossMusic.OPTION_KEY, BossMusic.VOLUME);
        }
    }
}
