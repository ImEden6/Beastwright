package com.mervyn.beastwright.client;

import com.mervyn.beastwright.block.HouseMapTableBlock;
import com.mervyn.beastwright.block.HouseMapTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class HouseMapTableRenderer implements BlockEntityRenderer<HouseMapTableBlockEntity> {

    private static final float TOP = 14.1f / 16.0f;
    private static final float WIDTH = 14.0f / 16.0f;

    public HouseMapTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(HouseMapTableBlockEntity table, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        int id = HouseMapTableBlockEntity.mapAt(table.getBlockPos());
        MapItemSavedData map = table.getLevel().getMapData(MapItem.makeKey(id));
        if (map == null) {
            return;
        }
        float scale = WIDTH / HouseMapTableBlockEntity.SIZE;
        poses.pushPose();
        poses.translate(0.5f, TOP, 0.5f);
        poses.mulPose(Axis.YP.rotationDegrees(-table.getBlockState().getValue(HouseMapTableBlock.FACING).toYRot()));
        poses.mulPose(Axis.XP.rotationDegrees(90.0f));
        poses.scale(scale, scale, scale);
        poses.translate(-HouseMapTableBlockEntity.SIZE / 2.0f, -HouseMapTableBlockEntity.SIZE / 2.0f, 0.0f);
        Minecraft.getInstance().gameRenderer.getMapRenderer().render(poses, buffers, id, map, false, light);
        poses.popPose();
    }
}
