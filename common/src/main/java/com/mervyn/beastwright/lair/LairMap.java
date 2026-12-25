package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.registry.BWMaps;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.MapItemColor;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToIntFunction;

public enum LairMap implements StringRepresentable {

    SURFACE("surface", 0xB8863B, false, 3, 10, BWConfig::surfaceLairMapPrice,
            Set.of(BuiltInLootTables.VILLAGE_CARTOGRAPHER, BuiltInLootTables.SHIPWRECK_MAP, BuiltInLootTables.PILLAGER_OUTPOST)),
    UNDERGROUND("underground", 0x4F7F78, true, 5, 30, BWConfig::undergroundLairMapPrice,
            Set.of(BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.STRONGHOLD_LIBRARY));

    public static final Codec<LairMap> CODEC = StringRepresentable.fromEnum(LairMap::values);
    private static final int SEARCH_CHUNKS = 150;
    private static final byte ZOOM = 2;
    private static final int TRADES_BEFORE_RESTOCK = 12;
    private static final float PRICE_MULTIPLIER = 0.2f;

    private final String name;
    private final int color;
    private final boolean showsDepth;
    private final int tradeLevel;
    private final int tradeXp;
    private final ToIntFunction<BWConfig> price;
    private final Set<ResourceKey<LootTable>> chests;
    private final TagKey<Structure> lairs;
    private final ResourceKey<LootTable> loot;
    private final VillagerTrades.ItemListing trade = this::offer;

    LairMap(String name, int color, boolean showsDepth, int tradeLevel, int tradeXp, ToIntFunction<BWConfig> price, Set<ResourceKey<LootTable>> chests) {
        this.name = name;
        this.color = color;
        this.showsDepth = showsDepth;
        this.tradeLevel = tradeLevel;
        this.tradeXp = tradeXp;
        this.price = price;
        this.chests = chests;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair_map/" + name);
        this.lairs = TagKey.create(Registries.STRUCTURE, id);
        this.loot = ResourceKey.create(Registries.LOOT_TABLE, id);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public int tradeLevel() {
        return tradeLevel;
    }

    public static Optional<LootPool.Builder> poolFor(ResourceKey<LootTable> chest) {
        for (LairMap map : values()) {
            if (map.chests.contains(chest)) {
                return Optional.of(LootPool.lootPool().add(NestedLootTable.lootTableReference(map.loot)));
            }
        }
        return Optional.empty();
    }

    public VillagerTrades.ItemListing trade() {
        return trade;
    }

    private MerchantOffer offer(Entity trader, RandomSource random) {
        int emeralds = price.applyAsInt(BWConfig.get());
        if (emeralds == 0 || !(trader.level() instanceof ServerLevel level)) {
            return null;
        }
        ItemStack map = draw(level, trader.blockPosition());
        return map.isEmpty() ? null : new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.of(new ItemCost(Items.COMPASS)),
                map, TRADES_BEFORE_RESTOCK, tradeXp, PRICE_MULTIPLIER);
    }

    public ItemStack draw(ServerLevel level, BlockPos from) {
        StructureStart lair = nearest(level, new ChunkPos(from));
        if (lair == null) {
            return ItemStack.EMPTY;
        }
        BlockPos middle = lair.getBoundingBox().getCenter();
        ItemStack map = MapItem.create(level, middle.getX(), middle.getZ(), ZOOM, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(lair.getStructure());
        MapItemSavedData.addTargetDecoration(map, middle, "+", mark(id));
        map.set(BWMaps.LAIR_DIMENSION.get(), level.dimension());
        map.set(DataComponents.MAP_COLOR, new MapItemColor(color));
        map.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.beastwright.lair", Component.translatable(Util.makeDescriptionId("structure", id))));
        if (showsDepth) {
            map.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("filled_map.beastwright.depth", middle.getY())
                    .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))));
        }
        return map;
    }

    private Holder<MapDecorationType> mark(ResourceLocation lair) {
        MapDecorationType own = BuiltInRegistries.MAP_DECORATION_TYPE.get(lair);
        return BuiltInRegistries.MAP_DECORATION_TYPE.wrapAsHolder(own != null ? own : BWMaps.PLAIN_MARKS.get(this).get());
    }

    // vanilla's search marks one lair of every kind as mapped, not just the one it returns, so the rest would never get a map
    private StructureStart nearest(ServerLevel level, ChunkPos from) {
        if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) {
            return null;
        }
        record Spot(ChunkPos chunk, Structure lair, StructurePlacement placement) {
        }
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<Spot> spots = new ArrayList<>();
        for (Holder<Structure> lair : level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTagOrEmpty(lairs)) {
            for (StructurePlacement placement : state.getPlacementsForStructure(lair)) {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    for (int x = from.x - SEARCH_CHUNKS; x <= from.x + SEARCH_CHUNKS; x += spread.spacing()) {
                        for (int z = from.z - SEARCH_CHUNKS; z <= from.z + SEARCH_CHUNKS; z += spread.spacing()) {
                            spots.add(new Spot(spread.getPotentialStructureChunk(state.getLevelSeed(), x, z), lair.value(), spread));
                        }
                    }
                }
            }
        }
        spots.sort(Comparator.comparingInt(s -> s.chunk().distanceSquared(from)));
        StructureManager structures = level.structureManager();
        for (Spot spot : spots) {
            if (structures.checkStructurePresence(spot.chunk(), spot.lair(), spot.placement(), true) == StructureCheckResult.START_NOT_PRESENT) {
                continue;
            }
            StructureStart start = level.getChunk(spot.chunk().x, spot.chunk().z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(spot.lair());
            if (start != null && start.isValid() && start.canBeReferenced()) {
                structures.addReference(start);
                return start;
            }
        }
        return null;
    }
}
