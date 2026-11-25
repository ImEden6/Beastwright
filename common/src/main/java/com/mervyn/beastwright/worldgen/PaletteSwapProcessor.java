package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.registry.BWProcessors;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class PaletteSwapProcessor extends StructureProcessor {

    public static final MapCodec<PaletteSwapProcessor> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("theme").forGetter(p -> p.theme)
    ).apply(instance, PaletteSwapProcessor::new));

    private final String theme;

    public PaletteSwapProcessor(String theme) {
        this.theme = theme;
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
    protected StructureProcessorType<?> getType() {
        return BWProcessors.PALETTE_SWAP.get();
    }
}
