package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.lair.LairMapFunction;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class BWMaps {

    public static final List<String> LAIRS = List.of(
            "bathysphere_angler", "belfry_colossus", "cathedral_colossus", "chandelier_medusa", "colossus_marionette",
            "conservatory_stag", "cupola_orbweaver", "kintsugi_serpent", "lighthouse_bastion", "opera_house",
            "orrery_leviathan", "pneumatic_wyvern", "stained_glass_moth", "victorian_dragon"
    );
    public static final Set<ResourceLocation> MARKS = LAIRS.stream()
            .map(lair -> new ResourceLocation(Constants.MOD_ID, "lair/" + lair))
            .collect(Collectors.toUnmodifiableSet());

    public static final Supplier<LootItemFunctionType> LAIR_MAP =
            Services.REGISTRY.registerLootFunction("lair_map", () -> new LootItemFunctionType(new LairMapFunction.Serializer()));

    public static void init() {
    }
}
