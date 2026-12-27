package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class PaletteGameTests {

    static final List<String> THEMES = List.of(
            "foundry", "cathedral", "theatre", "observatory", "kiln", "ballroom", "glasshouse", "coastal", "pumpworks"
    );

    private static final List<Block> STAND_INS = List.of(
            Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL, Blocks.PURPUR_PILLAR, Blocks.COBBLESTONE,
            Blocks.POLISHED_GRANITE, Blocks.RED_NETHER_BRICKS, Blocks.RED_NETHER_BRICK_STAIRS,
            Blocks.RED_NETHER_BRICK_SLAB, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_STAIRS,
            Blocks.DARK_PRISMARINE_SLAB, Blocks.GLOWSTONE, Blocks.SOUL_LANTERN,
            Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.MAGENTA_STAINED_GLASS,
            Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.GLASS_PANE
    );

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        return PickedTests.of(List.of(
                new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".default_palettes_cover_every_role", "beastwright:gametest/floor",
                        20, 0, true, PaletteGameTests::defaultPalettesCoverEveryRole),
                new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".palette_swap_keeps_properties", "beastwright:gametest/floor",
                        20, 0, true, PaletteGameTests::paletteSwapKeepsProperties),
                new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".food_crates_become_stocked_barrels", "beastwright:gametest/floor",
                        20, 0, true, PaletteGameTests::foodCratesBecomeStockedBarrels)
        ));
    }

    private static Set<String> properties(Block block) {
        return block.getStateDefinition().getProperties().stream().map(Property::getName).collect(Collectors.toSet());
    }

    private static void defaultPalettesCoverEveryRole(GameTestHelper helper) {
        for (String theme : THEMES) {
            for (Block role : STAND_INS) {
                PaletteFragments.Pool pool = PaletteFragments.INSTANCE.pool(theme, role);
                helper.assertTrue(pool != null, theme + " has no rule for " + BuiltInRegistries.BLOCK.getKey(role));
                for (Block target : pool.blocks()) {
                    helper.assertTrue(properties(target).equals(properties(role)), theme + " maps " + BuiltInRegistries.BLOCK.getKey(role)
                            + " to " + BuiltInRegistries.BLOCK.getKey(target) + ", which has different block properties");
                }
            }
        }
        helper.succeed();
    }

    private static void foodCratesBecomeStockedBarrels(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CompoundTag tag = new CompoundTag();
        try {
            tag = TagParser.parseTag("""
                    {size:[2,1,1],entities:[],palette:[{Name:"minecraft:observer",Properties:{facing:"east",powered:"false"}},{Name:"minecraft:target"}],
                    blocks:[{pos:[0,0,0],state:0,nbt:{id:"minecraft:barrel",LootTable:"beastwright:lair/pantry"}},{pos:[1,0,0],state:1}]}""");
        } catch (CommandSyntaxException e) {
            helper.fail(e.getMessage());
        }
        StructureTemplate template = new StructureTemplate();
        template.load(level.holderLookup(Registries.BLOCK), tag);
        BlockPos at = new BlockPos(1, 2, 1);
        for (String theme : List.of("coastal", "foundry", "glasshouse", "pumpworks", "pantry")) {
            StructurePlaceSettings settings = new StructurePlaceSettings().addProcessor(new PaletteSwapProcessor(theme));
            template.placeInWorld(level, helper.absolutePos(at), helper.absolutePos(at), settings, level.random, Block.UPDATE_CLIENTS);
            helper.assertBlockPresent(Blocks.HAY_BLOCK, at.east());
            helper.assertBlockProperty(at, BarrelBlock.FACING, Direction.EAST);
            RandomizableContainerBlockEntity barrel = (RandomizableContainerBlockEntity) helper.getBlockEntity(at);
            barrel.unpackLootTable(null);
            helper.assertFalse(barrel.isEmpty(), theme + " has an empty food barrel");
            helper.setBlock(at, Blocks.AIR);
        }
        for (Block crop : List.of(Blocks.CARROTS, Blocks.POTATOES)) {
            PaletteFragments.Pool garden = PaletteFragments.INSTANCE.pool("pantry", crop);
            helper.assertTrue(garden != null && garden.blocks().containsAll(List.of(Blocks.CARROTS, Blocks.POTATOES)), crop + " can't turn into other crops");
        }
        BlockState carrots = Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 5);
        StructureTemplate.StructureBlockInfo info = new StructureTemplate.StructureBlockInfo(helper.absolutePos(at), carrots, null);
        BlockState grown = new PaletteSwapProcessor("pantry").processBlock(level, info.pos(), info.pos(), info, info, new StructurePlaceSettings()).state();
        helper.assertTrue(grown.is(Blocks.CARROTS) || grown.is(Blocks.POTATOES), "the garden grew " + grown);
        helper.assertTrue(grown.getValue(CropBlock.AGE) == 5, "the garden lost its age, got " + grown);
        helper.succeed();
    }

    private static void paletteSwapKeepsProperties(GameTestHelper helper) {
        BlockState stairs = Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST)
                .setValue(StairBlock.HALF, Half.TOP);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        StructureTemplate.StructureBlockInfo info = new StructureTemplate.StructureBlockInfo(pos, stairs, null);
        BlockState swapped = new PaletteSwapProcessor("foundry")
                .processBlock(helper.getLevel(), pos, pos, info, info, new StructurePlaceSettings())
                .state();
        helper.assertTrue(BuiltInRegistries.BLOCK.getKey(swapped.getBlock()).toString().equals("minecraft:deepslate_brick_stairs"),
                "foundry stairs should be deepslate brick stairs, got " + swapped);
        helper.assertTrue(swapped.getValue(StairBlock.FACING) == Direction.EAST && swapped.getValue(StairBlock.HALF) == Half.TOP,
                "stair facing and half should carry over, got " + swapped);
        BlockState unknown = new PaletteSwapProcessor("no_such_theme")
                .processBlock(helper.getLevel(), pos, pos, info, info, new StructurePlaceSettings())
                .state();
        helper.assertTrue(unknown == stairs, "an unknown theme should leave the stand-in alone");
        helper.succeed();
    }
}
