package com.mervyn.beastwright.platform;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.platform.services.IRegistryHelper;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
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

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

public class FabricRegistryHelper implements IRegistryHelper {

    @Override
    public <T extends Block> Supplier<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> block) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
        T registered = Registry.register(BuiltInRegistries.BLOCK, key, block.apply(BlockBehaviour.Properties.of().setId(key)));
        return () -> registered;
    }

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name, BiFunction<BlockPos, BlockState, T> factory, Supplier<? extends Block> block) {
        BlockEntityType<T> registered = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                FabricBlockEntityTypeBuilder.create(factory::apply, block.get()).build()
        );
        return () -> registered;
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> item) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
        T registered = Registry.register(BuiltInRegistries.ITEM, key, item.apply(new Item.Properties().setId(key)));
        return () -> registered;
    }

    @Override
    public Supplier<Item> registerSpawnEgg(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        return registerItem(name, properties -> new SpawnEggItem(properties.spawnEgg(type.get())));
    }

    @Override
    public <T> Supplier<DataComponentType<T>> registerDataComponent(String name, Supplier<DataComponentType<T>> type) {
        DataComponentType<T> registered = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public Supplier<CreativeModeTab> registerCreativeTab(
            String name,
            Component title,
            Supplier<ItemStack> icon,
            Supplier<List<ItemStack>> items
    ) {
        CreativeModeTab tab = FabricCreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((params, output) -> items.get().forEach(output::accept))
                .build();
        CreativeModeTab registered = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                tab
        );
        return () -> registered;
    }

    @Override
    public <P extends StructureProcessor> Supplier<StructureProcessorType<P>> registerStructureProcessor(
            String name,
            Supplier<StructureProcessorType<P>> type
    ) {
        StructureProcessorType<P> registered = Registry.register(
                BuiltInRegistries.STRUCTURE_PROCESSOR,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public <S extends Structure> Supplier<StructureType<S>> registerStructureType(String name, Supplier<StructureType<S>> type) {
        StructureType<S> registered = Registry.register(
                BuiltInRegistries.STRUCTURE_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public <P extends StructurePlacement> Supplier<StructurePlacementType<P>> registerStructurePlacement(String name, Supplier<StructurePlacementType<P>> type) {
        StructurePlacementType<P> registered = Registry.register(
                BuiltInRegistries.STRUCTURE_PLACEMENT,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public Supplier<StructurePieceType> registerStructurePiece(String name, Supplier<StructurePieceType> type) {
        StructurePieceType registered = Registry.register(
                BuiltInRegistries.STRUCTURE_PIECE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, Supplier<EntityType.Builder<T>> type) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
        EntityType<T> registered = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type.get().build(key));
        return () -> registered;
    }

    @Override
    public Supplier<SoundEvent> registerSound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, name);
        SoundEvent registered = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        return () -> registered;
    }

    @Override
    public Supplier<MapDecorationType> registerMapDecoration(String name, Supplier<MapDecorationType> type) {
        MapDecorationType registered = Registry.register(
                BuiltInRegistries.MAP_DECORATION_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public <F extends LootItemFunction> Supplier<MapCodec<F>> registerLootFunction(String name, Supplier<MapCodec<F>> type) {
        MapCodec<F> registered = Registry.register(
                BuiltInRegistries.LOOT_FUNCTION_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }

    @Override
    public <N extends NumberProvider> Supplier<MapCodec<N>> registerNumberProvider(String name, Supplier<MapCodec<N>> type) {
        MapCodec<N> registered = Registry.register(
                BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                type.get()
        );
        return () -> registered;
    }
}
