package com.mervyn.beastwright.worldgen;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class LairCount extends SavedData {

    private static final Factory<LairCount> FACTORY = new Factory<>(LairCount::new, LairCount::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    // chunks generate on other threads, and those can't ask the level for its saved data
    @Nullable
    private static volatile LairCount current;

    private final Map<ResourceLocation, LongSet> spots = new HashMap<>();

    public static void open(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            current = level.getDataStorage().computeIfAbsent(FACTORY, Constants.MOD_ID + "_lairs");
        }
    }

    static boolean hasRoom(ResourceLocation lair, int most, ChunkPos chunk) {
        LairCount count = current;
        return most == BWConfig.NO_LIMIT || (count == null ? most > 0 : count.room(lair, most, chunk));
    }

    static boolean take(ResourceLocation lair, int most, ChunkPos chunk) {
        LairCount count = current;
        return count == null || count.add(lair, most, chunk);
    }

    public synchronized boolean room(ResourceLocation lair, int most, ChunkPos chunk) {
        LongSet taken = spots.getOrDefault(lair, LongSet.of());
        return most == BWConfig.NO_LIMIT || taken.contains(chunk.toLong()) || taken.size() < most;
    }

    public synchronized boolean add(ResourceLocation lair, int most, ChunkPos chunk) {
        if (!room(lair, most, chunk)) {
            return false;
        }
        if (spots.computeIfAbsent(lair, l -> new LongOpenHashSet()).add(chunk.toLong())) {
            setDirty();
        }
        return true;
    }

    public static LairCount load(CompoundTag tag, HolderLookup.Provider registries) {
        LairCount count = new LairCount();
        for (String lair : tag.getAllKeys()) {
            count.spots.put(ResourceLocation.parse(lair), new LongOpenHashSet(tag.getLongArray(lair)));
        }
        return count;
    }

    @Override
    public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        spots.forEach((lair, chunks) -> tag.putLongArray(lair.toString(), chunks.toLongArray()));
        return tag;
    }
}
