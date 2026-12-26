package com.mervyn.beastwright.client;

import com.mervyn.beastwright.lair.LairMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class LairMarks {

    private static final List<Consumer<Set<Mark>>> MAP_MODS = new ArrayList<>();

    public record Mark(ResourceLocation icon, BlockPos pos, ResourceKey<Level> dimension, String name) {
    }

    public static void showOn(Consumer<Set<Mark>> mapMod) {
        MAP_MODS.add(mapMod);
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.player.tickCount % 20 != 0) {
            return;
        }
        Set<Mark> carried = new HashSet<>();
        Inventory inventory = mc.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            LairMapIcons.seen(stack);
            ResourceKey<Level> dimension = LairMap.dimensionOf(stack);
            ResourceLocation mark = LairMap.markOf(stack);
            if (dimension != null && mark != null) {
                for (Tag entry : stack.getTag().getList("Decorations", Tag.TAG_COMPOUND)) {
                    CompoundTag spot = (CompoundTag) entry;
                    carried.add(new Mark(LairMapIcons.texture(mark), BlockPos.containing(spot.getDouble("x"), 0, spot.getDouble("z")), dimension, stack.getHoverName().getString()));
                }
            }
        }
        MAP_MODS.forEach(mapMod -> mapMod.accept(carried));
    }
}
