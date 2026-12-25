package com.mervyn.beastwright.client;

import com.mervyn.beastwright.registry.BWMaps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.MapDecorations;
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
        if (MAP_MODS.isEmpty() || mc.player == null || mc.player.tickCount % 20 != 0) {
            return;
        }
        Set<Mark> carried = new HashSet<>();
        Inventory inventory = mc.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            ResourceKey<Level> dimension = stack.get(BWMaps.LAIR_DIMENSION.get());
            if (dimension != null) {
                for (MapDecorations.Entry entry : stack.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations().values()) {
                    ResourceLocation icon = entry.type().value().assetId().withPath(path -> "textures/map/decorations/" + path + ".png");
                    carried.add(new Mark(icon, BlockPos.containing(entry.x(), 0, entry.z()), dimension, stack.getHoverName().getString()));
                }
            }
        }
        MAP_MODS.forEach(mapMod -> mapMod.accept(carried));
    }
}
