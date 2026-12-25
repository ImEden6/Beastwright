package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairCountTest {

    private static final ResourceLocation OPERA = ResourceLocation.parse("beastwright:lair/opera_house");
    private static final ResourceLocation CHAPEL = ResourceLocation.parse("beastwright:lair/stained_glass_moth");

    @Test
    void stopsAtTheLimitAndRemembersIt() {
        LairCount count = new LairCount();
        assertTrue(count.add(OPERA, 2, new ChunkPos(0, 0)));
        assertTrue(count.add(OPERA, 2, new ChunkPos(-50, 7)));
        count = LairCount.load(count.save(new CompoundTag(), null), null);
        assertFalse(count.add(OPERA, 2, new ChunkPos(90, 90)));
        assertTrue(count.add(OPERA, 2, new ChunkPos(-50, 7)));
        assertTrue(count.add(CHAPEL, 1, new ChunkPos(90, 90)));
        assertTrue(count.add(OPERA, BWConfig.NO_LIMIT, new ChunkPos(90, 90)));
        assertFalse(count.add(CHAPEL, 0, new ChunkPos(1, 1)));
    }
}
