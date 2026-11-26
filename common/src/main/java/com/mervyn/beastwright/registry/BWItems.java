package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

public class BWItems {

    public static final Supplier<Item> BINDING_LOCKET = Services.REGISTRY.registerItem(
            "binding_locket",
            () -> new BindingItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
    );

    public static void init() {
    }
}
