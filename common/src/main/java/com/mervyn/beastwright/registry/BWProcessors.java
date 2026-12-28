package com.mervyn.beastwright.registry;

import com.mojang.serialization.MapCodec;
import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;

import java.util.function.Supplier;

public class BWProcessors {

    public static final Supplier<MapCodec<PaletteSwapProcessor>> PALETTE_SWAP =
            Services.REGISTRY.registerStructureProcessor(
                    "palette_swap",
                    () -> PaletteSwapProcessor.CODEC
            );

    public static void init() {
    }
}
