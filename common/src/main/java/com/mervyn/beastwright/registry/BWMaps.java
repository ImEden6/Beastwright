package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.lair.LairMapPrice;
import com.mojang.serialization.MapCodec;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.lair.LairMap;
import com.mervyn.beastwright.lair.LairMapFunction;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class BWMaps {

    public static final List<String> LAIRS = List.of(
            "bathysphere_angler", "belfry_colossus", "cathedral_colossus", "chandelier_medusa", "colossus_marionette",
            "conservatory_stag", "cupola_orbweaver", "kintsugi_serpent", "lighthouse_bastion", "opera_house",
            "orrery_leviathan", "pneumatic_wyvern", "stained_glass_moth", "victorian_dragon"
    );
    public static final Supplier<DataComponentType<ResourceKey<Level>>> LAIR_DIMENSION = Services.REGISTRY.registerDataComponent(
            "lair_dimension",
            () -> DataComponentType.<ResourceKey<Level>>builder().persistent(Level.RESOURCE_KEY_CODEC).networkSynchronized(ResourceKey.streamCodec(Registries.DIMENSION)).build()
    );
    public static final Map<LairMap, Supplier<MapDecorationType>> PLAIN_MARKS = new EnumMap<>(LairMap.class);

    static {
        LAIRS.forEach(lair -> mark("lair/" + lair));
        for (LairMap map : LairMap.values()) {
            PLAIN_MARKS.put(map, mark(map.getSerializedName() + "_lair"));
        }
    }

    public static final Supplier<MapCodec<LairMapFunction>> LAIR_MAP =
            Services.REGISTRY.registerLootFunction("lair_map", () -> LairMapFunction.CODEC);

    public static final Supplier<MapCodec<LairMapPrice>> LAIR_MAP_PRICE =
            Services.REGISTRY.registerNumberProvider("lair_map_price", () -> LairMapPrice.CODEC);

    private static Supplier<MapDecorationType> mark(String name) {
        Identifier icon = Identifier.fromNamespaceAndPath(Constants.MOD_ID, name);
        return Services.REGISTRY.registerMapDecoration(name, () -> new MapDecorationType(icon, true, MapDecorationType.NO_MAP_COLOR, true, false));
    }

    public static void init() {
    }
}
