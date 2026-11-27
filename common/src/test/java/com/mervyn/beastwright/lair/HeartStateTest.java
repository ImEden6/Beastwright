package com.mervyn.beastwright.lair;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeartStateTest {

    private static CompoundTag throughBytes(CompoundTag tag) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NbtIo.write(tag, new DataOutputStream(out));
        return NbtIo.read(new DataInputStream(new ByteArrayInputStream(out.toByteArray())), NbtAccounter.unlimitedHeap());
    }

    @Test
    void roundTripKeepsEveryField() throws IOException {
        HeartState state = new HeartState();
        state.configure(
                List.of(ResourceLocation.parse("beastwright:prima_marionette"), ResourceLocation.parse("beastwright:harlequin_marionette")),
                new BoundingBox(-18, 1, -22, 17, 21, 21),
                new BlockPos(0, 2, 6)
        );
        UUID prima = UUID.randomUUID();
        UUID harlequin = UUID.randomUUID();
        state.bosses().get(0).bind(prima);
        state.bosses().get(0).resolve();
        state.bosses().get(1).bind(harlequin);
        state.setSpawned(true);
        state.setAbsent(345);
        state.setReturning(12);

        HeartState loaded = HeartState.load(throughBytes(state.save()));

        assertEquals(2, loaded.bosses().size());
        assertEquals(ResourceLocation.parse("beastwright:prima_marionette"), loaded.bosses().get(0).type());
        assertEquals(prima, loaded.bosses().get(0).uuid());
        assertTrue(loaded.bosses().get(0).resolved());
        assertEquals(harlequin, loaded.bosses().get(1).uuid());
        assertFalse(loaded.bosses().get(1).resolved());
        assertEquals(new BoundingBox(-18, 1, -22, 17, 21, 21), loaded.arena());
        assertEquals(new BlockPos(0, 2, 6), loaded.spawn());
        assertTrue(loaded.spawned());
        assertFalse(loaded.defeated());
        assertFalse(loaded.allResolved());
        assertEquals(345, loaded.absent());
        assertEquals(12, loaded.returning());
    }

    @Test
    void defeatedHeartWithoutBossUuidSurvives() throws IOException {
        HeartState state = new HeartState();
        state.configure(List.of(ResourceLocation.parse("beastwright:victorian_dragon")), HeartState.DEFAULT_ARENA, HeartState.DEFAULT_SPAWN);
        state.bosses().getFirst().resolve();
        state.setDefeated(true);

        HeartState loaded = HeartState.load(throughBytes(state.save()));

        assertNull(loaded.bosses().getFirst().uuid());
        assertTrue(loaded.defeated());
        assertTrue(loaded.allResolved());
        assertEquals(-1, loaded.returning());
    }

    @Test
    void emptyTagLoadsAsFreshHeart() {
        HeartState loaded = HeartState.load(new CompoundTag());
        assertTrue(loaded.bosses().isEmpty());
        assertEquals(HeartState.DEFAULT_ARENA, loaded.arena());
        assertEquals(HeartState.DEFAULT_SPAWN, loaded.spawn());
        assertFalse(loaded.spawned());
        assertEquals(-1, loaded.returning());
    }

    @Test
    void arenaAndSpawnTurnWithTheTemplate() {
        HeartState state = new HeartState();
        state.configure(List.of(ResourceLocation.parse("beastwright:victorian_dragon")), new BoundingBox(-18, 1, -22, 17, 21, 21), new BlockPos(0, 2, 6));
        assertEquals(new BoundingBox(-18, 1, -22, 17, 21, 21), state.arena(Rotation.NONE));
        assertEquals(new BoundingBox(-21, 1, -18, 22, 21, 17), state.arena(Rotation.CLOCKWISE_90));
        assertEquals(new BoundingBox(-17, 1, -21, 18, 21, 22), state.arena(Rotation.CLOCKWISE_180));
        assertEquals(new BlockPos(-6, 2, 0), state.spawn(Rotation.CLOCKWISE_90));
        assertEquals(new BlockPos(0, 2, -6), state.spawn(Rotation.CLOCKWISE_180));
    }
}
