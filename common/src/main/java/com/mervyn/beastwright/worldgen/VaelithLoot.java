package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;

public final class VaelithLoot {

    public static final Set<ResourceLocation> VAULT_TABLES = Set.of(
            ResourceLocation.parse("vaelith:chests/sealed_vault"),
            ResourceLocation.parse("vaelith:chests/palace_treasury"),
            ResourceLocation.parse("vaelith:chests/catacomb_treasury")
    );

    private VaelithLoot() {
    }

    public static boolean isVaelithVault(ResourceLocation id) {
        return VAULT_TABLES.contains(id);
    }

    public static LootPool.Builder bindingLocketPool() {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(0.25f))
                .add(LootItem.lootTableItem(BWItems.BINDING_LOCKET.get()));
    }
}
