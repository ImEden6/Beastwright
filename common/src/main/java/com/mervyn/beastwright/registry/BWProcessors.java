package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

import java.util.function.Supplier;

public class BWProcessors {

    public static final Supplier<StructureProcessorType<PaletteSwapProcessor>> PALETTE_SWAP =
            Services.REGISTRY.registerStructureProcessor(
                    "palette_swap",
                    () -> () -> PaletteSwapProcessor.CODEC
            );

    public static void init() {
    }
}
