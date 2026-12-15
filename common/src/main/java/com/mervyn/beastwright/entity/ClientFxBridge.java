package com.mervyn.beastwright.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public final class ClientFxBridge {

    @FunctionalInterface
    public interface Handler {
        void onParticleKeyframe(Entity entity, String effect, String locator, Supplier<Vec3> aim);
    }

    private static Handler handler = (entity, effect, locator, aim) -> {};

    public static void setHandler(Handler h) {
        handler = h != null ? h : (entity, effect, locator, aim) -> {};
    }

    public static void onParticleKeyframe(Entity entity, String effect, String locator) {
        onParticleKeyframe(entity, effect, locator, () -> null);
    }

    public static void onParticleKeyframe(Entity entity, String effect, String locator, Supplier<Vec3> aim) {
        handler.onParticleKeyframe(entity, effect, locator, aim);
    }
}
