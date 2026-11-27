package com.mervyn.beastwright;

import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;

import java.util.List;

public class BeastwrightFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BWEntities.BOSSES.values().forEach(type -> EntityRendererRegistry.register(type.get(), NoopRenderer::new));
        for (var block : List.of(BWBlocks.PLACEHOLDER_LANTERN, BWBlocks.PLACEHOLDER_GRATE, BWBlocks.REWARD_VAULT)) {
            BlockRenderLayerMap.INSTANCE.putBlock(block.get(), RenderType.cutout());
        }
        for (var block : List.of(BWBlocks.PLACEHOLDER_GLASS, BWBlocks.PLACEHOLDER_GLASS_PANE, BWBlocks.PLACEHOLDER_GLASS_TINT)) {
            BlockRenderLayerMap.INSTANCE.putBlock(block.get(), RenderType.translucent());
        }
    }
}
