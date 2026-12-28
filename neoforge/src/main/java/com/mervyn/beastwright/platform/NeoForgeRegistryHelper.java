package com.mervyn.beastwright.platform;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.platform.services.IRegistryHelper;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

public class NeoForgeRegistryHelper implements IRegistryHelper {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Constants.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);
    private static final DeferredRegister<StructureProcessorType<?>> PROCESSORS = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, Constants.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Constants.MOD_ID);
    private static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Constants.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Constants.MOD_ID);
    private static final DeferredRegister<MapDecorationType> MAP_DECORATIONS = DeferredRegister.create(Registries.MAP_DECORATION_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends LootItemFunction>> LOOT_FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends NumberProvider>> NUMBER_PROVIDERS = DeferredRegister.create(Registries.LOOT_NUMBER_PROVIDER_TYPE, Constants.MOD_ID);

    @Override
    public <T extends Block> Supplier<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> block) {
        return BLOCKS.registerBlock(name, block);
    }

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block) {
        return BLOCK_ENTITIES.register(name, () -> new BlockEntityType<>(factory::apply, block.get()));
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> item) {
        return ITEMS.registerItem(name, item);
    }

    @Override
    public Supplier<Item> registerSpawnEgg(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        return ITEMS.registerItem(name, properties -> new SpawnEggItem(properties.spawnEgg(type.get())));
    }

    @Override
    public <T> Supplier<DataComponentType<T>> registerDataComponent(String name, Supplier<DataComponentType<T>> type) {
        return DATA_COMPONENTS.register(name, type);
    }

    @Override
    public Supplier<CreativeModeTab> registerCreativeTab(
            String name,
            Component title,
            Supplier<ItemStack> icon,
            Supplier<List<ItemStack>> items
    ) {
        return CREATIVE_TABS.register(name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((params, output) -> items.get().forEach(output::accept))
                .build());
    }

    @Override
    public <P extends StructureProcessor> Supplier<StructureProcessorType<P>> registerStructureProcessor(
            String name,
            Supplier<StructureProcessorType<P>> type
    ) {
        return PROCESSORS.register(name, type);
    }

    @Override
    public <S extends Structure> Supplier<StructureType<S>> registerStructureType(String name, Supplier<StructureType<S>> type) {
        return STRUCTURE_TYPES.register(name, type);
    }

    @Override
    public <P extends StructurePlacement> Supplier<StructurePlacementType<P>> registerStructurePlacement(String name, Supplier<StructurePlacementType<P>> type) {
        return STRUCTURE_PLACEMENTS.register(name, type);
    }

    @Override
    public Supplier<StructurePieceType> registerStructurePiece(String name, Supplier<StructurePieceType> type) {
        return STRUCTURE_PIECES.register(name, type);
    }

    @Override
    public <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, Supplier<EntityType.Builder<T>> type) {
        return ENTITY_TYPES.register(name, id -> type.get().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    @Override
    public Supplier<SoundEvent> registerSound(String name) {
        return SOUNDS.register(name, SoundEvent::createVariableRangeEvent);
    }

    @Override
    public Supplier<MapDecorationType> registerMapDecoration(String name, Supplier<MapDecorationType> type) {
        return MAP_DECORATIONS.register(name, type);
    }

    @Override
    public <F extends LootItemFunction> Supplier<MapCodec<F>> registerLootFunction(String name, Supplier<MapCodec<F>> type) {
        return LOOT_FUNCTIONS.register(name, type);
    }

    @Override
    public <N extends NumberProvider> Supplier<MapCodec<N>> registerNumberProvider(String name, Supplier<MapCodec<N>> type) {
        return NUMBER_PROVIDERS.register(name, type);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
        ITEMS.register(eventBus);
        DATA_COMPONENTS.register(eventBus);
        CREATIVE_TABS.register(eventBus);
        PROCESSORS.register(eventBus);
        STRUCTURE_TYPES.register(eventBus);
        STRUCTURE_PIECES.register(eventBus);
        STRUCTURE_PLACEMENTS.register(eventBus);
        ENTITY_TYPES.register(eventBus);
        SOUNDS.register(eventBus);
        MAP_DECORATIONS.register(eventBus);
        LOOT_FUNCTIONS.register(eventBus);
        NUMBER_PROVIDERS.register(eventBus);
    }
}
