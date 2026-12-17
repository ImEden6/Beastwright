package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.item.BoundBoss;
import com.mervyn.beastwright.item.BoundLocketItem;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

public class BWItems {

    public static final Supplier<DataComponentType<BoundBoss>> BOUND_BOSS = Services.REGISTRY.registerDataComponent(
            "bound_boss",
            () -> DataComponentType.<BoundBoss>builder().persistent(BoundBoss.CODEC).networkSynchronized(BoundBoss.STREAM_CODEC).build()
    );

    public static final Supplier<Item> BINDING_LOCKET = Services.REGISTRY.registerItem(
            "binding_locket",
            () -> new BindingItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC))
    );

    public static final Supplier<Item> BOUND_LOCKET = Services.REGISTRY.registerItem(
            "bound_locket",
            () -> new BoundLocketItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
    );

    public static void init() {
    }
}
