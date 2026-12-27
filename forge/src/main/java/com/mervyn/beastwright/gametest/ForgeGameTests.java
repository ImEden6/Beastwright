package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ForgeGameTests {

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        MinecraftForge.EVENT_BUS.addListener((ServerStartingEvent e) -> {
            if (e.getServer() instanceof GameTestServer server) {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            }
        });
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
