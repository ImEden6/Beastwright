package com.mervyn.beastwright.entity;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

final class Shove {

    private static final double GRACE_SCALE = 0.2;

    private Shove() {
    }

    static void push(LivingEntity entity, double x, double y, double z) {
        double scale = entity.isInWater() && entity.hasEffect(MobEffects.DOLPHINS_GRACE) ? GRACE_SCALE : 1.0;
        entity.push(x * scale, y, z * scale);
        entity.hurtMarked = true;
    }
}
