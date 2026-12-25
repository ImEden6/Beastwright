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
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.worldgen.ConfiguredLair;
import com.mervyn.beastwright.worldgen.LairCount;
import com.mervyn.beastwright.worldgen.MothNightSpawner;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import com.mervyn.beastwright.worldgen.VaelithLoot;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.npc.VillagerProfession;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class BeastwrightFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Beastwright.init();
        BWEntities.BOSSES.values().forEach(type -> FabricDefaultAttributeRegistry.register(type.get(), LairBossStub.createAttributes()));
        FabricDefaultAttributeRegistry.register(BWEntities.COLOSSUS_MARIONETTE.get(), ColossusMarionette.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.PRIMA_MARIONETTE.get(), PrimaMarionette.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.HARLEQUIN_MARIONETTE.get(), HarlequinMarionette.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.CONSERVATORY_STAG.get(), ConservatoryStag.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.STAINED_GLASS_MOTH.get(), StainedGlassMoth.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.LIGHTHOUSE_BASTION.get(), LighthouseBastion.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.BELFRY_COLOSSUS.get(), BelfryColossus.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.CATHEDRAL_COLOSSUS.get(), CathedralColossus.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.PNEUMATIC_WYVERN.get(), PneumaticWyvern.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.KINTSUGI_SERPENT.get(), KintsugiSerpent.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.CHANDELIER_MEDUSA.get(), ChandelierMedusa.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.CUPOLA_ORBWEAVER.get(), CupolaOrbweaver.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.BATHYSPHERE_ANGLER.get(), BathysphereAngler.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.ORRERY_LEVIATHAN.get(), OrreryLeviathan.createAttributes());
        FabricDefaultAttributeRegistry.register(BWEntities.VICTORIAN_DRAGON.get(), com.mervyn.beastwright.entity.VictorianDragon.createAttributes());
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> PaletteFragments.INSTANCE.tagsChanged());
        ServerLifecycleEvents.SERVER_STARTING.register(server -> ConfiguredLair.configure(server.registryAccess()));
        ServerWorldEvents.LOAD.register((server, level) -> LairCount.open(level));
        ServerTickEvents.START_WORLD_TICK.register(Interiors::tick);
        ServerTickEvents.END_WORLD_TICK.register(MothNightSpawner::tick);
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (VaelithLoot.isVaelithVault(key.location())) {
                tableBuilder.withPool(VaelithLoot.bindingLocketPool());
            }
            LairMap.poolFor(key).ifPresent(tableBuilder::withPool);
        });
        for (LairMap map : LairMap.values()) {
            TradeOfferHelper.registerVillagerOffers(VillagerProfession.CARTOGRAPHER, map.tradeLevel(), trades -> trades.add(map.trade()));
        }
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "palette");
            }

            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepProfiler, ProfilerFiller applyProfiler, Executor bgExecutor, Executor gameExecutor) {
                return PaletteFragments.INSTANCE.reload(barrier, manager, prepProfiler, applyProfiler, bgExecutor, gameExecutor);
            }
        });
    }
}
