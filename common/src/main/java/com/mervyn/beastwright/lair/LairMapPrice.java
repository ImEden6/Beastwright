package com.mervyn.beastwright.lair;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

public record LairMapPrice(LairMap lairs) implements NumberProvider {

    public static final MapCodec<LairMapPrice> CODEC = LairMap.CODEC.fieldOf("lairs").xmap(LairMapPrice::new, LairMapPrice::lairs);

    @Override
    public float getFloat(LootContext context) {
        return lairs.price();
    }

    @Override
    public MapCodec<LairMapPrice> codec() {
        return CODEC;
    }
}
