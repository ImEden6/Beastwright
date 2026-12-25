package com.mervyn.beastwright;

import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mervyn.beastwright.entity.CathedralColossus;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.ColossusMarionette;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import com.mervyn.beastwright.entity.PrimaMarionette;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.gametest.GateGameTests;
import com.mervyn.beastwright.gametest.HitboxGameTests;
import com.mervyn.beastwright.gametest.HouseGameTests;
import com.mervyn.beastwright.gametest.LairGameTests;
import com.mervyn.beastwright.gametest.PaletteGameTests;
import com.mervyn.beastwright.gametest.TameGameTests;
import com.mervyn.beastwright.gametest.WalkInGameTests;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.platform.NeoForgeRegistryHelper;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.worldgen.ConfiguredLair;
import com.mervyn.beastwright.worldgen.LairCount;
import com.mervyn.beastwright.worldgen.MothNightSpawner;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import com.mervyn.beastwright.worldgen.VaelithLoot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

@Mod(Constants.MOD_ID)
public class BeastwrightNeoForge {

    public BeastwrightNeoForge(IEventBus eventBus) {
        Beastwright.init();
        NeoForgeRegistryHelper.register(eventBus);
        eventBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(GateGameTests.class);
            // Create sends packets to every player that joins, and the other tests' mock players can't take them
            if (ModList.get().isLoaded("create")) {
                return;
            }
            e.register(LairGameTests.class);
            e.register(TameGameTests.class);
            e.register(HitboxGameTests.class);
            e.register(HouseGameTests.class);
            e.register(WalkInGameTests.class);
            e.register(PaletteGameTests.class);
        });
        eventBus.addListener((EntityAttributeCreationEvent e) -> {
            BWEntities.BOSSES.values().forEach(type -> e.put(type.get(), LairBossStub.createAttributes().build()));
            e.put(BWEntities.COLOSSUS_MARIONETTE.get(), ColossusMarionette.createAttributes().build());
            e.put(BWEntities.PRIMA_MARIONETTE.get(), PrimaMarionette.createAttributes().build());
            e.put(BWEntities.HARLEQUIN_MARIONETTE.get(), HarlequinMarionette.createAttributes().build());
            e.put(BWEntities.CONSERVATORY_STAG.get(), ConservatoryStag.createAttributes().build());
            e.put(BWEntities.STAINED_GLASS_MOTH.get(), StainedGlassMoth.createAttributes().build());
            e.put(BWEntities.LIGHTHOUSE_BASTION.get(), LighthouseBastion.createAttributes().build());
            e.put(BWEntities.BELFRY_COLOSSUS.get(), BelfryColossus.createAttributes().build());
            e.put(BWEntities.CATHEDRAL_COLOSSUS.get(), CathedralColossus.createAttributes().build());
            e.put(BWEntities.PNEUMATIC_WYVERN.get(), PneumaticWyvern.createAttributes().build());
            e.put(BWEntities.KINTSUGI_SERPENT.get(), KintsugiSerpent.createAttributes().build());
            e.put(BWEntities.CHANDELIER_MEDUSA.get(), ChandelierMedusa.createAttributes().build());
            e.put(BWEntities.CUPOLA_ORBWEAVER.get(), CupolaOrbweaver.createAttributes().build());
            e.put(BWEntities.BATHYSPHERE_ANGLER.get(), BathysphereAngler.createAttributes().build());
            e.put(BWEntities.ORRERY_LEVIATHAN.get(), OrreryLeviathan.createAttributes().build());
            e.put(BWEntities.VICTORIAN_DRAGON.get(), com.mervyn.beastwright.entity.VictorianDragon.createAttributes().build());
        });
        if (FMLEnvironment.dist.isClient()) {
            BeastwrightNeoForgeClient.register(eventBus);
        }
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> ConfiguredLair.configure(e.getServer().registryAccess()));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel server) {
                LairCount.open(server);
            }
        });
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(PaletteFragments.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> PaletteFragments.INSTANCE.tagsChanged());
        NeoForge.EVENT_BUS.addListener((LootTableLoadEvent e) -> {
            if (VaelithLoot.isVaelithVault(e.getName())) {
                e.getTable().addPool(VaelithLoot.bindingLocketPool().build());
            }
            LairMap.poolFor(e.getKey()).ifPresent(pool -> e.getTable().addPool(pool.build()));
        });
        NeoForge.EVENT_BUS.addListener((VillagerTradesEvent e) -> {
            if (e.getType() == VillagerProfession.CARTOGRAPHER) {
                for (LairMap map : LairMap.values()) {
                    e.getTrades().get(map.tradeLevel()).add(map.trade());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Pre e) -> {
            if (e.getLevel() instanceof ServerLevel server) {
                Interiors.tick(server);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel server) {
                MothNightSpawner.tick(server);
            }
        });
    }
}
