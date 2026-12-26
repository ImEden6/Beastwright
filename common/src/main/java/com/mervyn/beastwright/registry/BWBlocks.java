package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.block.HouseDoorBlock;
import com.mervyn.beastwright.block.HouseMapTableBlock;
import com.mervyn.beastwright.block.HouseSpyglassBlock;
import com.mervyn.beastwright.block.HouseWheelBlock;
import com.mervyn.beastwright.block.LairHeartBlock;
import com.mervyn.beastwright.block.RewardVaultBlock;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class BWBlocks {

    private static final List<Supplier<? extends Item>> BLOCK_ITEMS = new ArrayList<>();

    public static final Supplier<Block> LAIR_HEART = register("lair_heart", () -> new LairHeartBlock(BlockBehaviour.Properties.of()
            .strength(-1.0f, 3600000.0f)
            .sound(SoundType.METAL)
            .noLootTable()
            .pushReaction(PushReaction.BLOCK)));
    public static final Supplier<Block> REWARD_VAULT = register("reward_vault", () -> new RewardVaultBlock(BlockBehaviour.Properties.of()
            .requiresCorrectToolForDrops()
            .strength(3.5f, 1200.0f)
            .sound(SoundType.METAL)
            .noOcclusion()
            .pushReaction(PushReaction.BLOCK)
            .lightLevel(state -> state.getValue(RewardVaultBlock.SEALED) ? 0 : 7)));

    public static final Supplier<Block> HOUSE_PLASTER = house("house_plaster", () -> new Block(houseProps(SoundType.CALCITE)));
    public static final Supplier<Block> HOUSE_STONE = house("house_stone", () -> new Block(houseProps(SoundType.DEEPSLATE_TILES)));
    public static final Supplier<Block> HOUSE_TIMBER = house("house_timber", () -> new Block(houseProps(SoundType.WOOD)));
    public static final Supplier<Block> HOUSE_IRON = house("house_iron", () -> new Block(houseProps(SoundType.METAL)));
    public static final Supplier<Block> HOUSE_COPPER = house("house_copper", () -> new Block(houseProps(SoundType.COPPER)));
    public static final Supplier<Block> HOUSE_GLASS = house("house_glass", () -> new StainedGlassBlock(DyeColor.WHITE, houseProps(SoundType.GLASS)
            .noOcclusion()
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false)));
    public static final Supplier<Block> HOUSE_DOOR = house("house_door", () -> new HouseDoorBlock(houseProps(SoundType.WOOD).noOcclusion()));
    public static final Supplier<Block> HOUSE_WHEEL = house("house_wheel", () -> new HouseWheelBlock(houseProps(SoundType.WOOD).noOcclusion()));
    public static final Supplier<Block> HOUSE_MAP_TABLE = house("house_map_table", () -> new HouseMapTableBlock(houseProps(SoundType.WOOD).noOcclusion()));
    public static final Supplier<Block> HOUSE_SPYGLASS = house("house_spyglass", () -> new HouseSpyglassBlock(houseProps(SoundType.COPPER).noOcclusion()));

    private static BlockBehaviour.Properties houseProps(SoundType sound) {
        return BlockBehaviour.Properties.of()
                .strength(-1.0f, 3600000.0f)
                .sound(sound)
                .noLootTable()
                .pushReaction(PushReaction.BLOCK);
    }

    private static Supplier<Block> house(String name, Supplier<Block> factory) {
        return Services.REGISTRY.registerBlock(name, factory);
    }

    private static <T extends Block> Supplier<T> register(String name, Supplier<T> factory) {
        Supplier<T> block = Services.REGISTRY.registerBlock(name, factory);
        Supplier<Item> item = Services.REGISTRY.registerItem(name, () -> new BlockItem(block.get(), new Item.Properties()));
        BLOCK_ITEMS.add(item);
        return block;
    }

    public static List<Supplier<? extends Item>> allItems() {
        return Collections.unmodifiableList(BLOCK_ITEMS);
    }

    public static void init() {
    }
}
