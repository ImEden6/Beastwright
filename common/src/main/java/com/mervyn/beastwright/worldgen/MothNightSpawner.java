package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.entity.StainedGlassMoth;
import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class MothNightSpawner {

    private static final int NIGHTS_PER_MOTH = 4;
    private static final int DARK_SKY = 7;
    // how long a clear night keeps the open sky at DARK_SKY or below
    private static final int DARK_TICKS = 9625;
    private static final double MIN_DISTANCE = 12.0;
    private static final double MAX_DISTANCE = 24.0;

    private MothNightSpawner() {
    }

    public static void tick(ServerLevel level) {
        if (!BWConfig.get().wildMothDimensions().contains(level.dimension()) || level.isDay() || level.players().isEmpty()) {
            return;
        }
        if (level.random.nextInt(NIGHTS_PER_MOTH * DARK_TICKS) != 0) {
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
        double angle = level.random.nextDouble() * Mth.TWO_PI;
        double distance = Mth.lerp(level.random.nextDouble(), MIN_DISTANCE, MAX_DISTANCE);
        int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
        int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
        spawnAt(level, new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z));
    }

    @Nullable
    public static StainedGlassMoth spawnAt(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken() > DARK_SKY || !hasNearbyBlockLight(level, pos, 8, 10)) {
            return null;
        }
        StainedGlassMoth moth = BWEntities.STAINED_GLASS_MOTH.get().create(level);
        if (moth == null) {
            return null;
        }
        moth.setNightSpawn(true);
        moth.moveTo(pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5, level.random.nextFloat() * 360.0f, 0.0f);
        level.addFreshEntity(moth);
        return moth;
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
