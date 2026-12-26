package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWProcessors;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PaletteSwapProcessor extends StructureProcessor {

    private static final int FOOTING_DEPTH = 40;
    private static final int LANDING = 4;
    private static final int MAX_STEPS = 8;

    public static final Codec<PaletteSwapProcessor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("theme").forGetter(p -> p.theme),
            BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("footing").forGetter(p -> p.footing)
    ).apply(instance, PaletteSwapProcessor::new));

    private final String theme;
    private final Optional<Block> footing;

    public PaletteSwapProcessor(String theme) {
        this(theme, Optional.empty());
    }

    public PaletteSwapProcessor(String theme, Optional<Block> footing) {
        this.theme = theme;
        this.footing = footing;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(
            LevelReader level,
            BlockPos offset,
            BlockPos pos,
            StructureTemplate.StructureBlockInfo original,
            StructureTemplate.StructureBlockInfo current,
            StructurePlaceSettings settings
    ) {
        PaletteFragments.Pool pool = PaletteFragments.INSTANCE.pool(theme, current.state().getBlock());
        if (pool == null) {
            return current;
        }
        Block chosen = pool.pick(settings.getRandom(current.pos()));
        BlockState swapped = chosen.withPropertiesOf(current.state());
        return new StructureTemplate.StructureBlockInfo(current.pos(), swapped, current.nbt());
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(
            ServerLevelAccessor level,
            BlockPos offset,
            BlockPos pos,
            List<StructureTemplate.StructureBlockInfo> original,
            List<StructureTemplate.StructureBlockInfo> processed,
            StructurePlaceSettings settings
    ) {
        stayDry(settings);
        PaletteFragments.Pool pool = footing.map(f -> PaletteFragments.INSTANCE.pool(theme, f)).orElse(null);
        BoundingBox box = settings.getBoundingBox();
        if (pool == null || box == null) {
            return processed;
        }
        List<StructureTemplate.StructureBlockInfo> placed = new ArrayList<>(processed);
        Map<BlockPos, BlockPos> lowest = new HashMap<>();
        for (StructureTemplate.StructureBlockInfo info : processed) {
            if (info.pos().getY() <= offset.getY() + 1 && info.state().blocksMotion()) {
                lowest.merge(info.pos().atY(0), info.pos(), (a, b) -> a.getY() < b.getY() ? a : b);
            }
        }
        for (StructureTemplate.StructureBlockInfo info : processed) {
            if (info.pos().getY() == offset.getY() + 1 && info.state().getBlock() instanceof StairBlock) {
                Direction out = settings.getRotation().rotate(info.state().getValue(StairBlock.FACING)).getOpposite();
                BlockPos step = info.pos().relative(out).below();
                for (int i = 0; i < LANDING && lowest.containsKey(step.atY(0)); i++) {
                    step = step.relative(out);
                }
                extendSteps(level, box, info.state(), step, out, lowest, placed);
            }
        }
        for (BlockPos base : lowest.values()) {
            if (box.isInside(base)) {
                BlockPos below = base.below();
                for (int i = 0; i < FOOTING_DEPTH && !level.getBlockState(below).blocksMotion(); i++) {
                    placed.add(new StructureTemplate.StructureBlockInfo(below, pool.pick(settings.getRandom(below)).defaultBlockState(), null));
                    below = below.below();
                }
            }
        }
        return placed;
    }

    private static void stayDry(StructurePlaceSettings settings) {
        if (settings.getProcessors().contains(BlockIgnoreProcessor.STRUCTURE_BLOCK)) {
            settings.setKeepLiquids(false);
        }
    }

    private static void extendSteps(
            ServerLevelAccessor level,
            BoundingBox box,
            BlockState stairs,
            BlockPos step,
            Direction out,
            Map<BlockPos, BlockPos> lowest,
            List<StructureTemplate.StructureBlockInfo> placed
    ) {
        BoundingBox loaded = box.inflatedBy(15);
        for (int i = 0; i < MAX_STEPS && loaded.isInside(step) && !lowest.containsKey(step.atY(0)); i++) {
            BlockState ground = level.getBlockState(step);
            if (ground.blocksMotion() && !ground.is(stairs.getBlock())) {
                return;
            }
            placed.add(new StructureTemplate.StructureBlockInfo(step, stairs, null));
            lowest.put(step.atY(0), step);
            step = step.relative(out).below();
        }
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return BWProcessors.PALETTE_SWAP.get();
    }
}
