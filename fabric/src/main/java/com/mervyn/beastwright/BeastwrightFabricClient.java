package com.mervyn.beastwright;

import com.mervyn.beastwright.client.AnglerHypnoRingRenderer;
import com.mervyn.beastwright.client.BastionTremor;
import com.mervyn.beastwright.client.BathysphereAnglerRenderer;
import com.mervyn.beastwright.client.BeamRenderer;
import com.mervyn.beastwright.client.BelfryColossusRenderer;
import com.mervyn.beastwright.client.BossBars;
import com.mervyn.beastwright.client.BossMusic;
import com.mervyn.beastwright.client.CathedralColossusRenderer;
import com.mervyn.beastwright.client.ChandelierMedusaRenderer;
import com.mervyn.beastwright.client.ColossusMarionetteRenderer;
import com.mervyn.beastwright.client.ConservatoryStagRenderer;
import com.mervyn.beastwright.client.CupolaOrbweaverRenderer;
import com.mervyn.beastwright.client.HarlequinMarionetteRenderer;
import com.mervyn.beastwright.client.HouseMapTableRenderer;
import com.mervyn.beastwright.client.KintsugiKilnShardRenderer;
import com.mervyn.beastwright.client.KintsugiSerpentRenderer;
import com.mervyn.beastwright.client.LairMarks;
import com.mervyn.beastwright.client.LighthouseBastionRenderer;
import com.mervyn.beastwright.client.MedusaNovaRingRenderer;
import com.mervyn.beastwright.client.MothTornadoRenderer;
import com.mervyn.beastwright.client.OrreryLeviathanRenderer;
import com.mervyn.beastwright.client.OrreryNovaRingRenderer;
import com.mervyn.beastwright.client.PneumaticAirLanceRenderer;
import com.mervyn.beastwright.client.PneumaticWyvernRenderer;
import com.mervyn.beastwright.client.PrimaMarionetteRenderer;
import com.mervyn.beastwright.client.StainedGlassMothRenderer;
import com.mervyn.beastwright.client.VictorianDragonRenderer;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.client.fx.BedrockParticleLoader;
import com.mervyn.beastwright.entity.ClientFxBridge;
import com.mervyn.beastwright.registry.BWBlockEntities;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class BeastwrightFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientFxBridge.setHandler(BedrockParticleEngine::onKeyframe);
        BWEntities.BOSSES.values().forEach(type -> EntityRendererRegistry.register(type.get(), NoopRenderer::new));
        EntityRendererRegistry.register(BWEntities.COLOSSUS_MARIONETTE.get(), ColossusMarionetteRenderer::new);
        EntityRendererRegistry.register(BWEntities.PRIMA_MARIONETTE.get(), PrimaMarionetteRenderer::new);
        EntityRendererRegistry.register(BWEntities.HARLEQUIN_MARIONETTE.get(), HarlequinMarionetteRenderer::new);
        EntityRendererRegistry.register(BWEntities.CONSERVATORY_STAG.get(), ConservatoryStagRenderer::new);
        EntityRendererRegistry.register(BWEntities.STAINED_GLASS_MOTH.get(), StainedGlassMothRenderer::new);
        EntityRendererRegistry.register(BWEntities.MOTH_PRISM_BEAM.get(), context -> new BeamRenderer<>(context, "moth_prism_beam", 2.0f, "head_focus"));
        EntityRendererRegistry.register(BWEntities.MOTH_TORNADO.get(), MothTornadoRenderer::new);
        EntityRendererRegistry.register(BWEntities.LIGHTHOUSE_BASTION.get(), LighthouseBastionRenderer::new);
        EntityRendererRegistry.register(BWEntities.BELFRY_COLOSSUS.get(), BelfryColossusRenderer::new);
        EntityRendererRegistry.register(BWEntities.CATHEDRAL_COLOSSUS.get(), CathedralColossusRenderer::new);
        EntityRendererRegistry.register(BWEntities.PNEUMATIC_WYVERN.get(), PneumaticWyvernRenderer::new);
        EntityRendererRegistry.register(BWEntities.PNEUMATIC_AIR_LANCE.get(), PneumaticAirLanceRenderer::new);
        EntityRendererRegistry.register(BWEntities.KINTSUGI_SERPENT.get(), KintsugiSerpentRenderer::new);
        EntityRendererRegistry.register(BWEntities.KINTSUGI_KILN_SHARD.get(), KintsugiKilnShardRenderer::new);
        EntityRendererRegistry.register(BWEntities.KINTSUGI_MOLTEN_BEAM.get(), context -> new BeamRenderer<>(context, "kintsugi_molten_beam", 3.0f, "mouth_kiln"));
        EntityRendererRegistry.register(BWEntities.CHANDELIER_MEDUSA.get(), ChandelierMedusaRenderer::new);
        EntityRendererRegistry.register(BWEntities.MEDUSA_NOVA_RING.get(), MedusaNovaRingRenderer::new);
        EntityRendererRegistry.register(BWEntities.CUPOLA_ORBWEAVER.get(), CupolaOrbweaverRenderer::new);
        EntityRendererRegistry.register(BWEntities.CUPOLA_MOONBEAM.get(), context -> new BeamRenderer<>(context, "cupola_moonbeam", 2.0f, "dome_focus"));
        EntityRendererRegistry.register(BWEntities.BATHYSPHERE_ANGLER.get(), BathysphereAnglerRenderer::new);
        EntityRendererRegistry.register(BWEntities.ANGLER_HYPNO_RING.get(), AnglerHypnoRingRenderer::new);
        EntityRendererRegistry.register(BWEntities.ORRERY_LEVIATHAN.get(), OrreryLeviathanRenderer::new);
        EntityRendererRegistry.register(BWEntities.ORRERY_MAW_BEAM.get(), context -> new BeamRenderer<>(context, "orrery_maw_beam", 4.0f, "maw_beam"));
        EntityRendererRegistry.register(BWEntities.ORRERY_NOVA_RING.get(), OrreryNovaRingRenderer::new);
        EntityRendererRegistry.register(BWEntities.VICTORIAN_DRAGON.get(), VictorianDragonRenderer::new);
        EntityRendererRegistry.register(BWEntities.BOSS_PART.get(), NoopRenderer::new);
        BlockEntityRenderers.register(BWBlockEntities.HOUSE_MAP_TABLE.get(), HouseMapTableRenderer::new);
        reload("bedrock_particles", BedrockParticleLoader.INSTANCE);
        reload("boss_music", BossMusic.INSTANCE);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level != null && !mc.isPaused()) {
                BedrockParticleEngine.tick(mc.level);
                BossBars.tick(mc.level);
                BastionTremor.tick(mc);
                LairMarks.tick(mc);
            }
        });
        for (var block : List.of(BWBlocks.REWARD_VAULT, BWBlocks.HOUSE_GLASS)) {
            BlockRenderLayerMap.INSTANCE.putBlock(block.get(), RenderType.cutout());
        }
    }

    private static void reload(String name, PreparableReloadListener listener) {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name);
            }

            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepProfiler, ProfilerFiller applyProfiler, Executor bgExecutor, Executor gameExecutor) {
                return listener.reload(barrier, manager, prepProfiler, applyProfiler, bgExecutor, gameExecutor);
            }
        });
    }
}
