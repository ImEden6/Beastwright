package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ForgeGameTests {

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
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
