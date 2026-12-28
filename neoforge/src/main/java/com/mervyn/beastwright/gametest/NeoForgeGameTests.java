package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class NeoForgeGameTests {

    @SubscribeEvent
    static void register(RegisterGameTestsEvent event) {
        List<TestFunction> tests = new ArrayList<>(TestRegistry.gates());
        // Create sends packets to every player that joins, and the other tests' mock players can't take them
        if (!ModList.get().isLoaded("create")) {
            tests.addAll(TestRegistry.everythingElse());
        }
        TestRegistry.register(tests, event::registerEnvironment, event::registerTest);
    }

    @SubscribeEvent
    static void started(ServerStartedEvent event) {
        TestRegistry.raiseGround(event.getServer());
    }
}
