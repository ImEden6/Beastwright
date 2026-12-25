package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.item.BoundBoss;
import com.mervyn.beastwright.item.BoundLocketItem;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.List;
import java.util.function.Supplier;

public class BWItems {

    private static final int UNTINTED = 0xFFFFFF;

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

    public static final List<Supplier<Item>> SPAWN_EGGS = List.of(
            spawnEgg("victorian_dragon", BWEntities.VICTORIAN_DRAGON),
            spawnEgg("pneumatic_wyvern", BWEntities.PNEUMATIC_WYVERN),
            spawnEgg("lighthouse_bastion", BWEntities.LIGHTHOUSE_BASTION),
            spawnEgg("cupola_orbweaver", BWEntities.CUPOLA_ORBWEAVER),
            spawnEgg("chandelier_medusa", BWEntities.CHANDELIER_MEDUSA),
            spawnEgg("bathysphere_angler", BWEntities.BATHYSPHERE_ANGLER),
            spawnEgg("orrery_leviathan", BWEntities.ORRERY_LEVIATHAN),
            spawnEgg("kintsugi_serpent", BWEntities.KINTSUGI_SERPENT),
            spawnEgg("belfry_colossus", BWEntities.BELFRY_COLOSSUS),
            spawnEgg("cathedral_colossus", BWEntities.CATHEDRAL_COLOSSUS),
            spawnEgg("colossus_marionette", BWEntities.COLOSSUS_MARIONETTE),
            spawnEgg("prima_marionette", BWEntities.PRIMA_MARIONETTE),
            spawnEgg("harlequin_marionette", BWEntities.HARLEQUIN_MARIONETTE),
            spawnEgg("conservatory_stag", BWEntities.CONSERVATORY_STAG),
            spawnEgg("stained_glass_moth", BWEntities.STAINED_GLASS_MOTH)
    );

    private static Supplier<Item> spawnEgg(String boss, Supplier<? extends EntityType<? extends Mob>> type) {
        return Services.REGISTRY.registerSpawnEgg(boss + "_spawn_egg", type, UNTINTED, new Item.Properties());
    }

    public static void init() {
    }
}
