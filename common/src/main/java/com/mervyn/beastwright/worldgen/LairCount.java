package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class LairCount extends SavedData {

    public static final Codec<LairCount> CODEC = Codec.unboundedMap(Identifier.CODEC, Codec.LONG_STREAM.<LongSet>xmap(s -> new LongOpenHashSet(s.toArray()), LongSet::longStream))
            .xmap(LairCount::new, LairCount::spots);
    public static final SavedDataType<LairCount> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "lairs"), LairCount::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    // chunks generate on other threads, and those can't ask the level for its saved data
    @Nullable
    private static volatile LairCount current;

    private final Map<Identifier, LongSet> spots = new HashMap<>();

    public LairCount() {
    }

    private LairCount(Map<Identifier, LongSet> spots) {
        this.spots.putAll(spots);
    }

    public static void open(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            current = level.getDataStorage().computeIfAbsent(TYPE);
        }
    }

    static boolean hasRoom(Identifier lair, int most, ChunkPos chunk) {
        LairCount count = current;
        return most == BWConfig.NO_LIMIT || (count == null ? most > 0 : count.room(lair, most, chunk));
    }

    static boolean take(Identifier lair, int most, ChunkPos chunk) {
        LairCount count = current;
        return count == null || count.add(lair, most, chunk);
    }

    public synchronized boolean room(Identifier lair, int most, ChunkPos chunk) {
        LongSet taken = spots.getOrDefault(lair, LongSet.of());
        return most == BWConfig.NO_LIMIT || taken.contains(chunk.pack()) || taken.size() < most;
    }

    public synchronized boolean add(Identifier lair, int most, ChunkPos chunk) {
        if (!room(lair, most, chunk)) {
            return false;
        }
        if (spots.computeIfAbsent(lair, l -> new LongOpenHashSet()).add(chunk.pack())) {
            setDirty();
        }
        return true;
    }

    private synchronized Map<Identifier, LongSet> spots() {
        return spots.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> new LongOpenHashSet(e.getValue())));
    }
}
