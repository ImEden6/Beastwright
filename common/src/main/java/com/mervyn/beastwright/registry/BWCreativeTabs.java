package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class BWCreativeTabs {

    public static final Supplier<CreativeModeTab> MAIN = Services.REGISTRY.registerCreativeTab(
            "victorian_dragon",
            Component.translatable("itemGroup.beastwright"),
            () -> new ItemStack(BWItems.BINDING_LOCKET.get()),
            (params, output) -> {
                BWBlocks.allItems().forEach(item -> output.accept(item.get()));
                output.accept(BWItems.BINDING_LOCKET.get());
                BWItems.SPAWN_EGGS.forEach(egg -> output.accept(egg.get()));
            }
    );

    public static void init() {
    }
}
