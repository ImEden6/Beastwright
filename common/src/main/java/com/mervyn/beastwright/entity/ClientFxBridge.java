package com.mervyn.beastwright.entity;

import net.minecraft.world.entity.Entity;

public final class ClientFxBridge {

    @FunctionalInterface
    public interface Handler {
        void onParticleKeyframe(Entity entity, String effect, String locator);
    }

    private static Handler handler = (entity, effect, locator) -> {};

    public static void setHandler(Handler h) {
        handler = h != null ? h : (entity, effect, locator) -> {};
    }

    public static void onParticleKeyframe(Entity entity, String effect, String locator) {
        handler.onParticleKeyframe(entity, effect, locator);
    }
}
