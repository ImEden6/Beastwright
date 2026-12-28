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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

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
        ServerLevelEvents.LOAD.register((server, level) -> LairCount.open(level));
        ServerTickEvents.START_LEVEL_TICK.register(Interiors::tick);
        ServerTickEvents.END_LEVEL_TICK.register(MothNightSpawner::tick);
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (VaelithLoot.isVaelithVault(key.identifier())) {
                tableBuilder.withPool(VaelithLoot.bindingLocketPool());
            }
            LairMap.poolFor(key).ifPresent(tableBuilder::withPool);
        });
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "palette"), PaletteFragments.INSTANCE);
    }
}
