package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class BWEntities {

    public static final TagKey<EntityType<?>> TAMEABLE_BOSSES = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "tameable_bosses")
    );

    public static final List<String> BOSS_NAMES = List.of(
            "victorian_dragon", "belfry_colossus", "orrery_leviathan", "colossus_marionette", "prima_marionette",
            "harlequin_marionette", "cathedral_colossus", "kintsugi_serpent", "chandelier_medusa", "cupola_orbweaver",
            "stained_glass_moth", "conservatory_stag", "lighthouse_bastion", "pneumatic_wyvern", "bathysphere_angler"
    );

    public static final Map<String, Supplier<EntityType<LairBossStub>>> BOSSES = new LinkedHashMap<>();

    static {
        for (String name : BOSS_NAMES) {
            BOSSES.put(name, Services.REGISTRY.registerEntity(name, () -> EntityType.Builder.of(LairBossStub::new, MobCategory.MONSTER)
                    .sized(1.0f, 2.0f)
                    .clientTrackingRange(10)
                    .build(name)));
        }
    }

    public static EntityType<LairBossStub> boss(String name) {
        return BOSSES.get(name).get();
    }

    public static void init() {
    }
}
