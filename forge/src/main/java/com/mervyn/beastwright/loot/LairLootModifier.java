package com.mervyn.beastwright.loot;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.worldgen.VaelithLoot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.Optional;

public class LairLootModifier extends LootModifier {

    public static final Codec<LairLootModifier> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, LairLootModifier::new));
    private static final String POOL = Constants.MOD_ID;

    public LairLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        // Forge doesn't fire LootTableLoadEvent for a table that a datapack in the world replaces
        ResourceLocation id = context.getQueriedLootTableId();
        poolFor(id).filter(pool -> context.getLevel().getServer().getLootData().getLootTable(id).getPool(POOL) == null)
                .ifPresent(pool -> pool.build().addRandomItems(loot::add, context));
        return loot;
    }

    public static Optional<LootPool.Builder> poolFor(ResourceLocation table) {
        Optional<LootPool.Builder> pool = VaelithLoot.isVaelithVault(table) ? Optional.of(VaelithLoot.bindingLocketPool()) : LairMap.poolFor(table);
        return pool.map(p -> p.name(POOL));
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
