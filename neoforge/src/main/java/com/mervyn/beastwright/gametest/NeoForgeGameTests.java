package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class NeoForgeGameTests {

    @SubscribeEvent
    static void register(RegisterGameTestsEvent event) {
        event.register(GateGameTests.class);
        // Create sends packets to every player that joins, and the other tests' mock players can't take them
        if (ModList.get().isLoaded("create")) {
            return;
        }
        event.register(LairGameTests.class);
        event.register(TameGameTests.class);
        event.register(HitboxGameTests.class);
        event.register(HouseGameTests.class);
        event.register(WalkInGameTests.class);
        event.register(TravelGameTests.class);
        event.register(PaletteGameTests.class);
    }
}
