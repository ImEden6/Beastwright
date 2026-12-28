package com.mervyn.beastwright.mixin;

import com.mervyn.beastwright.worldgen.LairStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GeodeFeature.class)
public class GeodeFeatureMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void beastwright$keepOutOfLairs(FeaturePlaceContext<GeodeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int min = context.config().minGenOffset();
        int max = context.config().maxGenOffset();
        BoundingBox reach = BoundingBox.fromCorners(origin.offset(min, min, min), origin.offset(max, max, max));
        StructureManager structures = level.getLevel().structureManager();
        int x0 = SectionPos.blockToSectionCoord(reach.minX());
        int x1 = SectionPos.blockToSectionCoord(reach.maxX());
        int z0 = SectionPos.blockToSectionCoord(reach.minZ());
        int z1 = SectionPos.blockToSectionCoord(reach.maxZ());
        if (level instanceof WorldGenRegion region) {
            structures = structures.forWorldGenRegion(region);
            // a region can't be written past its neighbour chunks, and asking it for their structures there throws
            ChunkPos center = region.getCenter();
            x0 = Math.max(x0, center.x() - 1);
            x1 = Math.min(x1, center.x() + 1);
            z0 = Math.max(z0, center.z() - 1);
            z1 = Math.min(z1, center.z() + 1);
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                // a neighbour can name a lair that starts one chunk past what the region may read, and looking that up throws
                if (level instanceof WorldGenRegion && level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet().stream()
                        .anyMatch(e -> e.getKey() instanceof LairStructure && e.getValue().longStream().anyMatch(c -> !level.hasChunk(ChunkPos.getX(c), ChunkPos.getZ(c))))) {
                    cir.setReturnValue(false);
                    return;
                }
                for (StructureStart start : structures.startsForStructure(new ChunkPos(x, z), s -> s instanceof LairStructure)) {
                    if (start.getPieces().stream().anyMatch(p -> p.getBoundingBox().intersects(reach))) {
                        cir.setReturnValue(false);
                        return;
                    }
                }
            }
        }
    }
}
