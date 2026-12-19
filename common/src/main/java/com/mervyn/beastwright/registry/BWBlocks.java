package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.block.HouseDoorBlock;
import com.mervyn.beastwright.block.LairBarsBlock;
import com.mervyn.beastwright.block.LairHeartBlock;
import com.mervyn.beastwright.block.LairStairBlock;
import com.mervyn.beastwright.block.RewardVaultBlock;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class BWBlocks {

    private static final List<Supplier<? extends Item>> BLOCK_ITEMS = new ArrayList<>();

    public static final Supplier<Block> PLACEHOLDER_WALL = register("placeholder_wall", () -> new Block(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_WALL_ALT = register("placeholder_wall_alt", () -> new Block(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_FLOOR = register("placeholder_floor", () -> new Block(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_TRIM = register("placeholder_trim", () -> new Block(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_PILLAR = register("placeholder_pillar", () -> new RotatedPillarBlock(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_STAIRS = register(
            "placeholder_stairs",
            () -> new LairStairBlock(PLACEHOLDER_WALL.get().defaultBlockState(), placeholderProps())
    );
    public static final Supplier<Block> PLACEHOLDER_SLAB = register("placeholder_slab", () -> new SlabBlock(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_PARAPET = register("placeholder_parapet", () -> new WallBlock(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_LIGHT = register(
            "placeholder_light",
            () -> new Block(placeholderProps().lightLevel(state -> 12))
    );
    public static final Supplier<Block> PLACEHOLDER_ROOF = register("placeholder_roof", () -> new Block(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_ROOF_STAIRS = register(
            "placeholder_roof_stairs",
            () -> new LairStairBlock(PLACEHOLDER_ROOF.get().defaultBlockState(), placeholderProps())
    );
    public static final Supplier<Block> PLACEHOLDER_ROOF_SLAB = register("placeholder_roof_slab", () -> new SlabBlock(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_TRIM_STAIRS = register(
            "placeholder_trim_stairs",
            () -> new LairStairBlock(PLACEHOLDER_TRIM.get().defaultBlockState(), placeholderProps())
    );
    public static final Supplier<Block> PLACEHOLDER_TRIM_SLAB = register("placeholder_trim_slab", () -> new SlabBlock(placeholderProps()));
    public static final Supplier<Block> PLACEHOLDER_LANTERN = register(
            "placeholder_lantern",
            () -> new LanternBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f, 6.0f)
                    .sound(SoundType.LANTERN)
                    .lightLevel(state -> 14)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY))
    );
    public static final Supplier<Block> PLACEHOLDER_GLASS = register(
            "placeholder_glass",
            () -> new StainedGlassBlock(DyeColor.CYAN, glassProps())
    );
    public static final Supplier<Block> PLACEHOLDER_GLASS_PANE = register(
            "placeholder_glass_pane",
            () -> new StainedGlassPaneBlock(DyeColor.CYAN, glassProps())
    );
    public static final Supplier<Block> PLACEHOLDER_METAL = register("placeholder_metal", () -> new Block(placeholderProps().sound(SoundType.METAL)));
    public static final Supplier<Block> PLACEHOLDER_METAL_TRIM = register("placeholder_metal_trim", () -> new Block(placeholderProps().sound(SoundType.METAL)));
    public static final Supplier<Block> PLACEHOLDER_GRATE = register(
            "placeholder_grate",
            () -> new LairBarsBlock(placeholderProps().sound(SoundType.METAL).noOcclusion())
    );
    public static final Supplier<Block> PLACEHOLDER_GLASS_TINT = register(
            "placeholder_glass_tint",
            () -> new StainedGlassBlock(DyeColor.MAGENTA, glassProps())
    );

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

    private static BlockBehaviour.Properties glassProps() {
        return BlockBehaviour.Properties.of()
                .strength(1.2f, 4.0f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .isValidSpawn((state, level, pos, entityType) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties placeholderProps() {
        return BlockBehaviour.Properties.of().strength(1.5f, 6.0f).sound(SoundType.STONE);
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
