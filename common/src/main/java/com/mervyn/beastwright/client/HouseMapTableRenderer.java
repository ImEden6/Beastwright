package com.mervyn.beastwright.client;

import com.mervyn.beastwright.block.HouseMapTableBlock;
import com.mervyn.beastwright.block.HouseMapTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class HouseMapTableRenderer implements BlockEntityRenderer<HouseMapTableBlockEntity, HouseMapTableRenderer.TableState> {

    private static final float TOP = 14.1f / 16.0f;
    private static final float WIDTH = 14.0f / 16.0f;

    public static class TableState extends BlockEntityRenderState {
        private final MapRenderState map = new MapRenderState();
        private boolean drawn;
        private float facing;
    }

    public HouseMapTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public TableState createRenderState() {
        return new TableState();
    }

    @Override
    public void extractRenderState(HouseMapTableBlockEntity table, TableState state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(table, state, partialTick, camera, breaking);
        MapId id = HouseMapTableBlockEntity.mapAt(table.getBlockPos());
        MapItemSavedData map = table.getLevel().getMapData(id);
        state.drawn = map != null;
        state.facing = table.getBlockState().getValue(HouseMapTableBlock.FACING).toYRot();
        if (map != null) {
            Minecraft.getInstance().getMapRenderer().extractRenderState(id, map, state.map);
        }
    }

    @Override
    public void submit(TableState state, PoseStack poses, SubmitNodeCollector tasks, CameraRenderState camera) {
        if (!state.drawn) {
            return;
        }
        float scale = WIDTH / HouseMapTableBlockEntity.SIZE;
        poses.pushPose();
        poses.translate(0.5f, TOP, 0.5f);
        poses.mulPose(Axis.YP.rotationDegrees(-state.facing));
        poses.mulPose(Axis.XP.rotationDegrees(90.0f));
        poses.scale(scale, scale, scale);
        poses.translate(-HouseMapTableBlockEntity.SIZE / 2.0f, -HouseMapTableBlockEntity.SIZE / 2.0f, 0.0f);
        Minecraft.getInstance().getMapRenderer().render(state.map, poses, tasks, false, state.lightCoords);
        poses.popPose();
    }
}
