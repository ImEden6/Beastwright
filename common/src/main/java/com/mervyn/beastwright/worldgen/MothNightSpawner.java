package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class MothNightSpawner {

    private MothNightSpawner() {
    }

    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(Level.OVERWORLD) || level.isDay() || level.players().isEmpty()) {
            return;
        }
        if (level.random.nextInt(2000) != 0) {
            return;
        }
        ServerPlayer player = level.players().get(level.random.nextInt(level.players().size()));
        if (player.isSpectator()) {
            return;
        }
        AABB box = player.getBoundingBox().inflate(128.0);
        if (!level.getEntitiesOfClass(StainedGlassMoth.class, box).isEmpty()) {
            return;
        }
        int dx = level.random.nextInt(48) - 24;
        int dz = level.random.nextInt(48) - 24;
        if (dx * dx + dz * dz < 144) {
            return;
        }
        int x = player.getBlockX() + dx;
        int z = player.getBlockZ() + dz;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.isLoaded(pos) || level.getBrightness(LightLayer.SKY, pos) > 7) {
            return;
        }
        if (!hasNearbyBlockLight(level, pos, 8, 10)) {
            return;
        }
        StainedGlassMoth moth = BWEntities.STAINED_GLASS_MOTH.get().create(level);
        if (moth == null) {
            return;
        }
        moth.setNightSpawn(true);
        moth.moveTo(x + 0.5, y + 2.0, z + 0.5, level.random.nextFloat() * 360.0f, 0.0f);
        level.addFreshEntity(moth);
    }

    private static boolean hasNearbyBlockLight(ServerLevel level, BlockPos center, int radius, int minLight) {
        for (int ox = -radius; ox <= radius; ox += 2) {
            for (int oy = -4; oy <= 4; oy += 2) {
                for (int oz = -radius; oz <= radius; oz += 2) {
                    if (level.getBrightness(LightLayer.BLOCK, center.offset(ox, oy, oz)) >= minLight) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
