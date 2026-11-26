package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.worldgen.PaletteFragments;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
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

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        return List.of(
                new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".default_palettes_cover_every_role", "beastwright:gametest/floor",
                        20, 0, true, PaletteGameTests::defaultPalettesCoverEveryRole),
                new TestFunction(Constants.MOD_ID, Constants.MOD_ID + ".palette_swap_keeps_properties", "beastwright:gametest/floor",
                        20, 0, true, PaletteGameTests::paletteSwapKeepsProperties)
        );
    }

    private static List<Block> placeholders() {
        return BWBlocks.allItems().stream()
                .map(item -> BuiltInRegistries.ITEM.getKey(item.get()))
                .filter(id -> id.getPath().startsWith("placeholder_"))
                .map(BuiltInRegistries.BLOCK::get)
                .toList();
    }

    private static Set<String> properties(Block block) {
        return block.getStateDefinition().getProperties().stream().map(Property::getName).collect(Collectors.toSet());
    }

    private static void defaultPalettesCoverEveryRole(GameTestHelper helper) {
        List<Block> roles = placeholders();
        helper.assertTrue(roles.size() == 21, "expected 21 placeholder roles, got " + roles.size());
        for (String theme : THEMES) {
            for (Block role : roles) {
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

    private static void paletteSwapKeepsProperties(GameTestHelper helper) {
        BlockState stairs = BWBlocks.PLACEHOLDER_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST)
                .setValue(StairBlock.HALF, Half.TOP);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        StructureTemplate.StructureBlockInfo info = new StructureTemplate.StructureBlockInfo(pos, stairs, null);
        BlockState swapped = new PaletteSwapProcessor("cathedral")
                .processBlock(helper.getLevel(), pos, pos, info, info, new StructurePlaceSettings())
                .state();
        helper.assertTrue(BuiltInRegistries.BLOCK.getKey(swapped.getBlock()).toString().equals("minecraft:stone_brick_stairs"),
                "cathedral stairs should be stone brick stairs, got " + swapped);
        helper.assertTrue(swapped.getValue(StairBlock.FACING) == Direction.EAST && swapped.getValue(StairBlock.HALF) == Half.TOP,
                "stair facing and half should carry over, got " + swapped);
        BlockState unknown = new PaletteSwapProcessor("no_such_theme")
                .processBlock(helper.getLevel(), pos, pos, info, info, new StructurePlaceSettings())
                .state();
        helper.assertTrue(unknown == stairs, "an unknown theme should leave the placeholder alone");
        helper.succeed();
    }
}
