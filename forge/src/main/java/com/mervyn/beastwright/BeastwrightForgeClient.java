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
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public class BeastwrightForgeClient {

    public static void register(IEventBus eventBus) {
        ClientFxBridge.setHandler(BedrockParticleEngine::onKeyframe);
        eventBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            BWEntities.BOSSES.values().forEach(type -> e.registerEntityRenderer(type.get(), NoopRenderer::new));
            e.registerEntityRenderer(BWEntities.COLOSSUS_MARIONETTE.get(), ColossusMarionetteRenderer::new);
            e.registerEntityRenderer(BWEntities.PRIMA_MARIONETTE.get(), PrimaMarionetteRenderer::new);
            e.registerEntityRenderer(BWEntities.HARLEQUIN_MARIONETTE.get(), HarlequinMarionetteRenderer::new);
            e.registerEntityRenderer(BWEntities.CONSERVATORY_STAG.get(), ConservatoryStagRenderer::new);
            e.registerEntityRenderer(BWEntities.STAINED_GLASS_MOTH.get(), StainedGlassMothRenderer::new);
            e.registerEntityRenderer(BWEntities.MOTH_PRISM_BEAM.get(), context -> new BeamRenderer<>(context, "moth_prism_beam", 2.0f, "head_focus"));
            e.registerEntityRenderer(BWEntities.MOTH_TORNADO.get(), MothTornadoRenderer::new);
            e.registerEntityRenderer(BWEntities.LIGHTHOUSE_BASTION.get(), LighthouseBastionRenderer::new);
            e.registerEntityRenderer(BWEntities.BELFRY_COLOSSUS.get(), BelfryColossusRenderer::new);
            e.registerEntityRenderer(BWEntities.CATHEDRAL_COLOSSUS.get(), CathedralColossusRenderer::new);
            e.registerEntityRenderer(BWEntities.PNEUMATIC_WYVERN.get(), PneumaticWyvernRenderer::new);
            e.registerEntityRenderer(BWEntities.PNEUMATIC_AIR_LANCE.get(), PneumaticAirLanceRenderer::new);
            e.registerEntityRenderer(BWEntities.KINTSUGI_SERPENT.get(), KintsugiSerpentRenderer::new);
            e.registerEntityRenderer(BWEntities.KINTSUGI_KILN_SHARD.get(), KintsugiKilnShardRenderer::new);
            e.registerEntityRenderer(BWEntities.KINTSUGI_MOLTEN_BEAM.get(), context -> new BeamRenderer<>(context, "kintsugi_molten_beam", 3.0f, "mouth_kiln"));
            e.registerEntityRenderer(BWEntities.CHANDELIER_MEDUSA.get(), ChandelierMedusaRenderer::new);
            e.registerEntityRenderer(BWEntities.MEDUSA_NOVA_RING.get(), MedusaNovaRingRenderer::new);
            e.registerEntityRenderer(BWEntities.CUPOLA_ORBWEAVER.get(), CupolaOrbweaverRenderer::new);
            e.registerEntityRenderer(BWEntities.CUPOLA_MOONBEAM.get(), context -> new BeamRenderer<>(context, "cupola_moonbeam", 2.0f, "dome_focus"));
            e.registerEntityRenderer(BWEntities.BATHYSPHERE_ANGLER.get(), BathysphereAnglerRenderer::new);
            e.registerEntityRenderer(BWEntities.ANGLER_HYPNO_RING.get(), AnglerHypnoRingRenderer::new);
            e.registerEntityRenderer(BWEntities.ORRERY_LEVIATHAN.get(), OrreryLeviathanRenderer::new);
            e.registerEntityRenderer(BWEntities.ORRERY_MAW_BEAM.get(), context -> new BeamRenderer<>(context, "orrery_maw_beam", 4.0f, "maw_beam"));
            e.registerEntityRenderer(BWEntities.ORRERY_NOVA_RING.get(), OrreryNovaRingRenderer::new);
            e.registerEntityRenderer(BWEntities.VICTORIAN_DRAGON.get(), VictorianDragonRenderer::new);
            e.registerEntityRenderer(BWEntities.BOSS_PART.get(), NoopRenderer::new);
            e.registerBlockEntityRenderer(BWBlockEntities.HOUSE_MAP_TABLE.get(), HouseMapTableRenderer::new);
        });
        eventBus.addListener((RegisterClientReloadListenersEvent e) -> {
            e.registerReloadListener(BedrockParticleLoader.INSTANCE);
            e.registerReloadListener(BossMusic.INSTANCE);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (e.phase == TickEvent.Phase.END && mc.level != null && !mc.isPaused()) {
                BedrockParticleEngine.tick(mc.level);
                BossBars.tick(mc.level);
                BastionTremor.tick(mc);
                LairMarks.tick(mc);
            }
        });
    }
}
