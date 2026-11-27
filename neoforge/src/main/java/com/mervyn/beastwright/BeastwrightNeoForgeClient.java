package com.mervyn.beastwright;

import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class BeastwrightNeoForgeClient {

    public static void register(IEventBus eventBus) {
        eventBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                BWEntities.BOSSES.values().forEach(type -> e.registerEntityRenderer(type.get(), NoopRenderer::new)));
    }
}
