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
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.platform.ForgeRegistryHelper;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.worldgen.ConfiguredLair;
import com.mervyn.beastwright.worldgen.LairCount;
import com.mervyn.beastwright.worldgen.MothNightSpawner;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import com.mervyn.beastwright.worldgen.VaelithLoot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class BeastwrightForge {

    public BeastwrightForge() {
        IEventBus eventBus = FMLJavaModLoadingContext.get().getModEventBus();
        Beastwright.init();
        ForgeRegistryHelper.register(eventBus);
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
            BeastwrightForgeClient.register(eventBus);
        }
        MinecraftForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> ConfiguredLair.configure(e.getServer().registryAccess()));
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel server) {
                LairCount.open(server);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(PaletteFragments.INSTANCE));
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> PaletteFragments.INSTANCE.tagsChanged());
        MinecraftForge.EVENT_BUS.addListener((LootTableLoadEvent e) -> {
            if (VaelithLoot.isVaelithVault(e.getName())) {
                e.getTable().addPool(VaelithLoot.bindingLocketPool().build());
            }
            LairMap.poolFor(e.getName()).ifPresent(pool -> e.getTable().addPool(pool.build()));
        });
        MinecraftForge.EVENT_BUS.addListener((VillagerTradesEvent e) -> {
            if (e.getType() == VillagerProfession.CARTOGRAPHER) {
                for (LairMap map : LairMap.values()) {
                    e.getTrades().get(map.tradeLevel()).add(map.trade());
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.LevelTickEvent e) -> {
            if (!(e.level instanceof ServerLevel server)) {
                return;
            }
            if (e.phase == TickEvent.Phase.START) {
                Interiors.tick(server);
            } else {
                MothNightSpawner.tick(server);
            }
        });
    }
}
