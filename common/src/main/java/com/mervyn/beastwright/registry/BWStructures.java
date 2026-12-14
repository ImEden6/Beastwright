package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.worldgen.LairCavernPiece;
import com.mervyn.beastwright.worldgen.LairStructure;
import com.mervyn.beastwright.worldgen.SpreadPlacement;
import com.mervyn.beastwright.worldgen.SurfaceLairStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.function.Supplier;

public class BWStructures {

    public static final Supplier<StructureType<LairStructure>> LAIR =
            Services.REGISTRY.registerStructureType("lair", () -> () -> LairStructure.CODEC);

    public static final Supplier<StructureType<SurfaceLairStructure>> SURFACE_LAIR =
            Services.REGISTRY.registerStructureType("surface_lair", () -> () -> SurfaceLairStructure.CODEC);

    public static final Supplier<StructurePieceType> LAIR_CAVERN =
            Services.REGISTRY.registerStructurePiece("lair_cavern", () -> (StructurePieceType.ContextlessType) LairCavernPiece::new);

    public static final Supplier<StructurePlacementType<SpreadPlacement>> SPREAD =
            Services.REGISTRY.registerStructurePlacement("spread", () -> () -> SpreadPlacement.CODEC);

    public static void init() {
    }
}
