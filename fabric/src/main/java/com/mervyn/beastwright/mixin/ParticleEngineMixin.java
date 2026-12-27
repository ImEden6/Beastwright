package com.mervyn.beastwright.mixin;

import com.google.common.collect.ImmutableList;
import com.mervyn.beastwright.client.fx.BedrockParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin {

    @Shadow
    @Final
    @Mutable
    private static List<ParticleRenderType> RENDER_ORDER;

    @Inject(method = "add", at = @At("HEAD"))
    private void beastwright$drawOurs(Particle particle, CallbackInfo ci) {
        if (particle instanceof BedrockParticle && !RENDER_ORDER.contains(particle.getRenderType())) {
            RENDER_ORDER = ImmutableList.<ParticleRenderType>builder().addAll(RENDER_ORDER).add(particle.getRenderType()).build();
        }
    }
}
