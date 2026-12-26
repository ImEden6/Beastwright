package com.mervyn.beastwright.client;

import com.mervyn.beastwright.lair.LairMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

// Map icons are a fixed list in 1.20.1, so the map carries the vanilla red X and the lair's own icon is drawn in its place
public class LairMapIcons {

    private static final Map<Integer, ResourceLocation> ICONS = new HashMap<>();

    public static ResourceLocation texture(ResourceLocation mark) {
        return mark.withPath(path -> "textures/map/decorations/" + path + ".png");
    }

    public static void seen(ItemStack stack) {
        Integer id = MapItem.getMapId(stack);
        if (id == null) {
            return;
        }
        ResourceLocation mark = LairMap.markOf(stack);
        if (mark == null) {
            ICONS.remove(id);
        } else {
            ICONS.put(id, texture(mark));
        }
    }

    public static boolean replaces(int map, MapDecoration decoration) {
        return decoration.getType() == MapDecoration.Type.TARGET_X && ICONS.containsKey(map);
    }

    // The same square MapRenderer draws for its own icons, on top of them
    public static void draw(int map, MapDecoration decoration, int depth, PoseStack poses, MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.translate(decoration.getX() / 2.0f + 64.0f, decoration.getY() / 2.0f + 64.0f, -0.02f);
        poses.mulPose(Axis.ZP.rotationDegrees(decoration.getRot() * 360 / 16.0f));
        poses.scale(4.0f, 4.0f, 3.0f);
        poses.translate(-0.125f, 0.125f, 0.0f);
        Matrix4f pose = poses.last().pose();
        float z = depth * -0.001f;
        VertexConsumer quad = buffers.getBuffer(RenderType.text(ICONS.get(map)));
        quad.vertex(pose, -1.0f, 1.0f, z).color(255, 255, 255, 255).uv(0.0f, 0.0f).uv2(light).endVertex();
        quad.vertex(pose, 1.0f, 1.0f, z).color(255, 255, 255, 255).uv(1.0f, 0.0f).uv2(light).endVertex();
        quad.vertex(pose, 1.0f, -1.0f, z).color(255, 255, 255, 255).uv(1.0f, 1.0f).uv2(light).endVertex();
        quad.vertex(pose, -1.0f, -1.0f, z).color(255, 255, 255, 255).uv(0.0f, 1.0f).uv2(light).endVertex();
        poses.popPose();
    }
}
