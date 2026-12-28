package com.mervyn.beastwright.mixin;

import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float beastwright$bossDamage(float amount, ServerLevel level, DamageSource source) {
        return source.getEntity() instanceof LairBoss boss ? boss.dealt(amount) : amount;
    }
}
