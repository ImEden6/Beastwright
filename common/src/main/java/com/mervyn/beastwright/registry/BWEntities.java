package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.AnglerHypnoRing;
import com.mervyn.beastwright.entity.BathysphereAngler;
import com.mervyn.beastwright.entity.BelfryColossus;
import com.mervyn.beastwright.entity.BossPart;
import com.mervyn.beastwright.entity.CathedralColossus;
import com.mervyn.beastwright.entity.ChandelierMedusa;
import com.mervyn.beastwright.entity.ColossusMarionette;
import com.mervyn.beastwright.entity.ConservatoryStag;
import com.mervyn.beastwright.entity.CupolaMoonbeam;
import com.mervyn.beastwright.entity.CupolaOrbweaver;
import com.mervyn.beastwright.entity.HarlequinMarionette;
import com.mervyn.beastwright.entity.KintsugiKilnShard;
import com.mervyn.beastwright.entity.KintsugiMoltenBeam;
import com.mervyn.beastwright.entity.KintsugiSerpent;
import com.mervyn.beastwright.entity.LairBossStub;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.MedusaNovaRing;
import com.mervyn.beastwright.entity.MothPrismBeam;
import com.mervyn.beastwright.entity.MothTornado;
import com.mervyn.beastwright.entity.OrreryLeviathan;
import com.mervyn.beastwright.entity.OrreryMawBeam;
import com.mervyn.beastwright.entity.OrreryNovaRing;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import com.mervyn.beastwright.entity.PneumaticWyvern;
import com.mervyn.beastwright.entity.PrimaMarionette;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.entity.VictorianDragon;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityAttachment;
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

    public static final List<String> BOSS_NAMES = List.of();

    public static final Map<String, Supplier<EntityType<LairBossStub>>> BOSSES = new LinkedHashMap<>();

    public static final Supplier<EntityType<ColossusMarionette>> COLOSSUS_MARIONETTE = Services.REGISTRY.registerEntity(
            "colossus_marionette",
            () -> EntityType.Builder.of(ColossusMarionette::new, MobCategory.MONSTER)
                    .sized(2.4f, 5.0f)
                    .clientTrackingRange(10)
                    .build("colossus_marionette")
    );

    public static final Supplier<EntityType<PrimaMarionette>> PRIMA_MARIONETTE = Services.REGISTRY.registerEntity(
            "prima_marionette",
            () -> EntityType.Builder.of(PrimaMarionette::new, MobCategory.MONSTER)
                    .sized(1.6f, 3.6f)
                    .clientTrackingRange(10)
                    .build("prima_marionette")
    );

    public static final Supplier<EntityType<HarlequinMarionette>> HARLEQUIN_MARIONETTE = Services.REGISTRY.registerEntity(
            "harlequin_marionette",
            () -> EntityType.Builder.of(HarlequinMarionette::new, MobCategory.MONSTER)
                    .sized(1.5f, 3.2f)
                    .clientTrackingRange(10)
                    .build("harlequin_marionette")
    );

    public static final Supplier<EntityType<ConservatoryStag>> CONSERVATORY_STAG = Services.REGISTRY.registerEntity(
            "conservatory_stag",
            () -> EntityType.Builder.of(ConservatoryStag::new, MobCategory.MONSTER)
                    .sized(2.6f, 4.2f)
                    .clientTrackingRange(10)
                    .build("conservatory_stag")
    );

    public static final Supplier<EntityType<StainedGlassMoth>> STAINED_GLASS_MOTH = Services.REGISTRY.registerEntity(
            "stained_glass_moth",
            () -> EntityType.Builder.of(StainedGlassMoth::new, MobCategory.MONSTER)
                    .sized(2.6f, 2.4f)
                    .clientTrackingRange(10)
                    .build("stained_glass_moth")
    );

    public static final Supplier<EntityType<MothPrismBeam>> MOTH_PRISM_BEAM = Services.REGISTRY.registerEntity(
            "moth_prism_beam",
            () -> EntityType.Builder.of(MothPrismBeam::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("moth_prism_beam")
    );

    public static final Supplier<EntityType<MothTornado>> MOTH_TORNADO = Services.REGISTRY.registerEntity(
            "moth_tornado",
            () -> EntityType.Builder.of(MothTornado::new, MobCategory.MISC)
                    .sized(1.4f, 3.8f)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .build("moth_tornado")
    );

    public static final Supplier<EntityType<LighthouseBastion>> LIGHTHOUSE_BASTION = Services.REGISTRY.registerEntity(
            "lighthouse_bastion",
            () -> EntityType.Builder.of(LighthouseBastion::new, MobCategory.MONSTER)
                    .sized(4.6f, 9.0f)
                    .attach(EntityAttachment.NAME_TAG, 0.0f, 16.7f, -0.56f)
                    .clientTrackingRange(10)
                    .build("lighthouse_bastion")
    );

    public static final Supplier<EntityType<BelfryColossus>> BELFRY_COLOSSUS = Services.REGISTRY.registerEntity(
            "belfry_colossus",
            () -> EntityType.Builder.of(BelfryColossus::new, MobCategory.MONSTER)
                    .sized(4.2f, 6.0f)
                    .clientTrackingRange(10)
                    .build("belfry_colossus")
    );

    public static final Supplier<EntityType<CathedralColossus>> CATHEDRAL_COLOSSUS = Services.REGISTRY.registerEntity(
            "cathedral_colossus",
            () -> EntityType.Builder.of(CathedralColossus::new, MobCategory.MONSTER)
                    .sized(4.2f, 6.0f)
                    .clientTrackingRange(10)
                    .build("cathedral_colossus")
    );

    public static final Supplier<EntityType<PneumaticWyvern>> PNEUMATIC_WYVERN = Services.REGISTRY.registerEntity(
            "pneumatic_wyvern",
            () -> EntityType.Builder.of(PneumaticWyvern::new, MobCategory.MONSTER)
                    .sized(3.8f, 4.0f)
                    .clientTrackingRange(10)
                    .build("pneumatic_wyvern")
    );

    public static final Supplier<EntityType<PneumaticAirLance>> PNEUMATIC_AIR_LANCE = Services.REGISTRY.registerEntity(
            "pneumatic_air_lance",
            () -> EntityType.Builder.of(PneumaticAirLance::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("pneumatic_air_lance")
    );

    public static final Supplier<EntityType<KintsugiSerpent>> KINTSUGI_SERPENT = Services.REGISTRY.registerEntity(
            "kintsugi_serpent",
            () -> EntityType.Builder.of(KintsugiSerpent::new, MobCategory.MONSTER)
                    .sized(3.2f, 5.2f)
                    .clientTrackingRange(10)
                    .build("kintsugi_serpent")
    );

    public static final Supplier<EntityType<KintsugiKilnShard>> KINTSUGI_KILN_SHARD = Services.REGISTRY.registerEntity(
            "kintsugi_kiln_shard",
            () -> EntityType.Builder.of(KintsugiKilnShard::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("kintsugi_kiln_shard")
    );

    public static final Supplier<EntityType<KintsugiMoltenBeam>> KINTSUGI_MOLTEN_BEAM = Services.REGISTRY.registerEntity(
            "kintsugi_molten_beam",
            () -> EntityType.Builder.of(KintsugiMoltenBeam::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("kintsugi_molten_beam")
    );

    public static final Supplier<EntityType<ChandelierMedusa>> CHANDELIER_MEDUSA = Services.REGISTRY.registerEntity(
            "chandelier_medusa",
            () -> EntityType.Builder.of(ChandelierMedusa::new, MobCategory.MONSTER)
                    .sized(2.8f, 5.4f)
                    .clientTrackingRange(10)
                    .build("chandelier_medusa")
    );

    public static final Supplier<EntityType<MedusaNovaRing>> MEDUSA_NOVA_RING = Services.REGISTRY.registerEntity(
            "medusa_nova_ring",
            () -> EntityType.Builder.of(MedusaNovaRing::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("medusa_nova_ring")
    );

    public static final Supplier<EntityType<CupolaOrbweaver>> CUPOLA_ORBWEAVER = Services.REGISTRY.registerEntity(
            "cupola_orbweaver",
            () -> EntityType.Builder.of(CupolaOrbweaver::new, MobCategory.MONSTER)
                    .sized(4.4f, 5.6f)
                    .clientTrackingRange(10)
                    .build("cupola_orbweaver")
    );

    public static final Supplier<EntityType<CupolaMoonbeam>> CUPOLA_MOONBEAM = Services.REGISTRY.registerEntity(
            "cupola_moonbeam",
            () -> EntityType.Builder.of(CupolaMoonbeam::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("cupola_moonbeam")
    );

    public static final Supplier<EntityType<BathysphereAngler>> BATHYSPHERE_ANGLER = Services.REGISTRY.registerEntity(
            "bathysphere_angler",
            () -> EntityType.Builder.of(BathysphereAngler::new, MobCategory.MONSTER)
                    .sized(3.8f, 3.6f)
                    .clientTrackingRange(10)
                    .build("bathysphere_angler")
    );

    public static final Supplier<EntityType<AnglerHypnoRing>> ANGLER_HYPNO_RING = Services.REGISTRY.registerEntity(
            "angler_hypno_ring",
            () -> EntityType.Builder.of(AnglerHypnoRing::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("angler_hypno_ring")
    );

    public static final Supplier<EntityType<OrreryLeviathan>> ORRERY_LEVIATHAN = Services.REGISTRY.registerEntity(
            "orrery_leviathan",
            () -> EntityType.Builder.of(OrreryLeviathan::new, MobCategory.MONSTER)
                    .sized(4.4f, 5.0f)
                    .clientTrackingRange(10)
                    .build("orrery_leviathan")
    );

    public static final Supplier<EntityType<OrreryMawBeam>> ORRERY_MAW_BEAM = Services.REGISTRY.registerEntity(
            "orrery_maw_beam",
            () -> EntityType.Builder.of(OrreryMawBeam::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("orrery_maw_beam")
    );

    public static final Supplier<EntityType<OrreryNovaRing>> ORRERY_NOVA_RING = Services.REGISTRY.registerEntity(
            "orrery_nova_ring",
            () -> EntityType.Builder.of(OrreryNovaRing::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("orrery_nova_ring")
    );

    public static final Supplier<EntityType<VictorianDragon>> VICTORIAN_DRAGON = Services.REGISTRY.registerEntity(
            "victorian_dragon",
            () -> EntityType.Builder.of(VictorianDragon::new, MobCategory.MONSTER)
                    .sized(4.6f, 5.0f)
                    .clientTrackingRange(12)
                    .build("victorian_dragon")
    );

    public static final Supplier<EntityType<BossPart>> BOSS_PART = Services.REGISTRY.registerEntity(
            "boss_part",
            () -> EntityType.Builder.<BossPart>of(BossPart::new, MobCategory.MISC)
                    .sized(1.0f, 1.0f)
                    .clientTrackingRange(12)
                    .updateInterval(Integer.MAX_VALUE)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .build("boss_part")
    );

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
