package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.registry.BWMaps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Set;

public class LairMapFunction extends LootItemConditionalFunction {

    public static final MapCodec<LairMapFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(LairMap.CODEC.fieldOf("lairs").forGetter(f -> f.lairs))
            .apply(i, LairMapFunction::new));

    private final LairMap lairs;

    private LairMapFunction(List<LootItemCondition> conditions, LairMap lairs) {
        super(conditions);
        this.lairs = lairs;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return lairs.draw(context.getLevel(), BlockPos.containing(context.getParam(LootContextParams.ORIGIN)));
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.ORIGIN);
    }

    @Override
    public LootItemFunctionType<LairMapFunction> getType() {
        return BWMaps.LAIR_MAP.get();
    }
}
