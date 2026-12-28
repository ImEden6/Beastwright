package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;

public final class VaelithLoot {

    public static final Set<Identifier> VAULT_TABLES = Set.of(
            Identifier.parse("vaelith:chests/sealed_vault"),
            Identifier.parse("vaelith:chests/palace_treasury"),
            Identifier.parse("vaelith:chests/catacomb_treasury")
    );

    private VaelithLoot() {
    }

    public static boolean isVaelithVault(Identifier id) {
        return VAULT_TABLES.contains(id);
    }

    public static LootPool.Builder bindingLocketPool() {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(0.25f))
                .add(LootItem.lootTableItem(BWItems.BINDING_LOCKET.get()));
    }
}
