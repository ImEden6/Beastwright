package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.lair.LairMapFunction;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

public class BWMaps {

    public static final Map<LairMap, Supplier<MapDecorationType>> MARKS = new EnumMap<>(LairMap.class);

    static {
        for (LairMap map : LairMap.values()) {
            String name = map.getSerializedName() + "_lair";
            ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, name);
            MARKS.put(map, Services.REGISTRY.registerMapDecoration(name, () -> new MapDecorationType(icon, true, map.color(), true, false)));
        }
    }

    public static final Supplier<LootItemFunctionType<LairMapFunction>> LAIR_MAP =
            Services.REGISTRY.registerLootFunction("lair_map", () -> new LootItemFunctionType<>(LairMapFunction.CODEC));

    public static void init() {
    }
}
