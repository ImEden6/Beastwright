package com.mervyn.beastwright.entity;

import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

public record Gait(Supplier<SoundEvent> step, int length, int... footfalls) {

    public boolean landed(double last, double now) {
        for (int fall : footfalls) {
            if (now >= last ? fall > last && fall <= now : fall > last || fall <= now) {
                return true;
            }
        }
        return false;
    }
}
