package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairCountTest {

    private static final Identifier OPERA = Identifier.parse("beastwright:lair/opera_house");
    private static final Identifier CHAPEL = Identifier.parse("beastwright:lair/stained_glass_moth");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void stopsAtTheLimitAndRemembersIt() {
        LairCount count = new LairCount();
        assertTrue(count.add(OPERA, 2, new ChunkPos(0, 0)));
        assertTrue(count.add(OPERA, 2, new ChunkPos(-50, 7)));
        count = LairCount.CODEC.parse(NbtOps.INSTANCE, LairCount.CODEC.encodeStart(NbtOps.INSTANCE, count).getOrThrow()).getOrThrow();
        assertFalse(count.add(OPERA, 2, new ChunkPos(90, 90)));
        assertTrue(count.add(OPERA, 2, new ChunkPos(-50, 7)));
        assertTrue(count.add(CHAPEL, 1, new ChunkPos(90, 90)));
        assertTrue(count.add(OPERA, BWConfig.NO_LIMIT, new ChunkPos(90, 90)));
        assertFalse(count.add(CHAPEL, 0, new ChunkPos(1, 1)));
    }
}
