package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class BWCreativeTabs {

    public static final Supplier<CreativeModeTab> MAIN = Services.REGISTRY.registerCreativeTab(
            "victorian_dragon",
            Component.translatable("itemGroup.beastwright"),
            () -> new ItemStack(BWItems.BINDING_LOCKET.get()),
            () -> Stream.of(BWBlocks.allItems(), List.of(BWItems.BINDING_LOCKET), BWItems.SPAWN_EGGS)
                    .flatMap(List::stream).map(item -> new ItemStack(item.get())).toList()
    );

    public static void init() {
    }
}
