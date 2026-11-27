package com.mervyn.beastwright;

import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.gametest.LairGameTests;
import com.mervyn.beastwright.gametest.PaletteGameTests;
import com.mervyn.beastwright.platform.NeoForgeRegistryHelper;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@Mod(Constants.MOD_ID)
public class BeastwrightNeoForge {

    public BeastwrightNeoForge(IEventBus eventBus) {
        Beastwright.init();
        NeoForgeRegistryHelper.register(eventBus);
        eventBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(LairGameTests.class);
            e.register(PaletteGameTests.class);
        });
        eventBus.addListener((EntityAttributeCreationEvent e) ->
                BWEntities.BOSSES.values().forEach(type -> e.put(type.get(), LairBossStub.createAttributes().build())));
        if (FMLEnvironment.dist.isClient()) {
            BeastwrightNeoForgeClient.register(eventBus);
        }
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(PaletteFragments.INSTANCE));
    }
}
