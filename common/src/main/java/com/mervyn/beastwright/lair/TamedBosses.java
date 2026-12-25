package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairKeeper;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TamedBosses extends SavedData {

    public static final int NO_ROOM = -1;
    private static final String ID = Constants.MOD_ID + "_tamed_bosses";
    private static final SavedData.Factory<TamedBosses> FACTORY = new SavedData.Factory<>(TamedBosses::new, TamedBosses::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    public static class Boss {
        private final UUID owner;
        private final ResourceLocation type;
        private Component name;
        private CompoundTag nbt;
        private int generation;
        private boolean stored;
        private long readyAt;
        private ResourceKey<Level> level = Level.OVERWORLD;
        private Vec3 pos = Vec3.ZERO;
        private float yRot;
        private double exit = 5.0;
        private int room = NO_ROOM;
        private boolean open;

        private Boss(UUID owner, ResourceLocation type, Component name, CompoundTag nbt, int generation, boolean stored, long readyAt) {
            this.owner = owner;
            this.type = type;
            this.name = name;
            this.nbt = nbt;
            this.generation = generation;
            this.stored = stored;
            this.readyAt = readyAt;
        }

        public UUID owner() {
            return owner;
        }

        public ResourceLocation type() {
            return type;
        }

        public Component name() {
            return name;
        }

        public CompoundTag nbt() {
            return nbt;
        }

        public int generation() {
            return generation;
        }

        public boolean stored() {
            return stored;
        }

        public long readyAt() {
            return readyAt;
        }

        public ResourceKey<Level> level() {
            return level;
        }

        public Vec3 pos() {
            return pos;
        }

        public float yRot() {
            return yRot;
        }

        public double exit() {
            return exit;
        }

        public int room() {
            return room;
        }

        public boolean open() {
            return open;
        }
    }

    private final Map<UUID, Boss> bosses = new HashMap<>();

    public static TamedBosses get(MinecraftServer server) {
        return get(server.overworld().getDataStorage());
    }

    public static TamedBosses get(DimensionDataStorage storage) {
        return storage.computeIfAbsent(FACTORY, ID);
    }

    @Nullable
    public Boss boss(UUID id) {
        return bosses.get(id);
    }

    public void bind(LairKeeper keeper) {
        CompoundTag nbt = keeper.saveWithoutId(new CompoundTag());
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(keeper.getType());
        bosses.put(keeper.getUUID(), new Boss(keeper.getOwnerUUID(), type, keeper.getName(), nbt, keeper.generation(), false, 0));
        seen(keeper);
        setDirty();
    }

    public boolean stale(LairKeeper keeper) {
        Boss boss = bosses.get(keeper.getUUID());
        return boss != null && (boss.stored || boss.generation != keeper.generation());
    }

    @Nullable
    public static LairKeeper find(UUID id, MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LairKeeper keeper) {
                return keeper;
            }
        }
        return null;
    }

    public void seen(LairKeeper keeper) {
        Boss boss = bosses.get(keeper.getUUID());
        if (boss == null || stale(keeper)) {
            return;
        }
        if (!keeper.position().equals(boss.pos) || keeper.level().dimension() != boss.level) {
            setDirty();
        }
        boss.level = keeper.level().dimension();
        boss.pos = keeper.position();
        boss.yRot = keeper.doorYaw();
        boss.exit = keeper.exitDistance();
    }

    public int moveIn(Boss boss) {
        if (boss.room == NO_ROOM) {
            boss.room = bosses.values().stream().mapToInt(Boss::room).max().orElse(NO_ROOM) + 1;
            setDirty();
        }
        return boss.room;
    }

    @Nullable
    public UUID tenant(int room) {
        return bosses.entrySet().stream().filter(e -> e.getValue().room == room).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    public boolean toggleOpen(UUID id) {
        Boss boss = bosses.get(id);
        boss.open = !boss.open;
        setDirty();
        return boss.open;
    }

    public void snapshot(LairKeeper keeper, CompoundTag nbt) {
        Boss boss = bosses.get(keeper.getUUID());
        if (boss == null || stale(keeper)) {
            return;
        }
        boss.nbt = nbt.copy();
        boss.name = keeper.getName();
        seen(keeper);
        setDirty();
    }

    public void fold(LairKeeper keeper) {
        Boss boss = bosses.get(keeper.getUUID());
        snapshot(keeper, keeper.saveWithoutId(new CompoundTag()));
        boss.stored = true;
        keeper.discard();
        setDirty();
    }

    public void breakDown(LairKeeper keeper) {
        Boss boss = bosses.get(keeper.getUUID());
        if (boss == null || stale(keeper)) {
            return;
        }
        CompoundTag nbt = keeper.saveWithoutId(new CompoundTag());
        nbt.putFloat("Health", keeper.getMaxHealth());
        nbt.remove("active_effects");
        seen(keeper);
        boss.nbt = nbt;
        boss.stored = true;
        ServerLevel overworld = keeper.getServer().overworld();
        int minutes = BWConfig.get().repairMinutes();
        boss.readyAt = overworld.getGameTime() + (long) minutes * SharedConstants.TICKS_PER_MINUTE;
        setDirty();
        ServerPlayer owner = keeper.getServer().getPlayerList().getPlayer(boss.owner);
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("message.beastwright.keeper.broke_down", boss.name, minutes));
        }
    }

    public boolean release(UUID id, ServerLevel level, Vec3 pos, float yRot) {
        Boss boss = bosses.get(id);
        if (!(BuiltInRegistries.ENTITY_TYPE.get(boss.type).create(level) instanceof LairKeeper keeper)) {
            return false;
        }
        CompoundTag nbt = boss.nbt.copy();
        nbt.remove("Flying");
        keeper.load(nbt);
        keeper.moveTo(pos.x, pos.y, pos.z, yRot, 0.0f);
        keeper.setYBodyRot(yRot);
        keeper.setYHeadRot(yRot);
        if (level.dimension().equals(Interiors.LEVEL) || !level.noCollision(keeper)) {
            return false;
        }
        for (ServerLevel other : level.getServer().getAllLevels()) {
            Entity old = other.getEntity(id);
            if (old != null) {
                old.discard();
            }
        }
        keeper.setGeneration(boss.generation);
        keeper.setDeltaMovement(Vec3.ZERO);
        keeper.fallDistance = 0.0f;
        keeper.deathTime = 0;
        keeper.hurtTime = 0;
        keeper.clearFire();
        if (keeper.isDeadOrDying()) {
            keeper.setHealth(keeper.getMaxHealth());
        }
        if (!level.addFreshEntity(keeper)) {
            return false;
        }
        boss.stored = false;
        boss.readyAt = 0;
        seen(keeper);
        setDirty();
        return true;
    }

    public boolean recall(UUID id, MinecraftServer server) {
        Boss boss = bosses.get(id);
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LairKeeper keeper) {
                if (!keeper.isAlive() && !stale(keeper)) {
                    return false;
                }
                snapshot(keeper, keeper.saveWithoutId(new CompoundTag()));
                keeper.discard();
            }
        }
        boss.generation++;
        boss.stored = true;
        setDirty();
        return true;
    }

    private static TamedBosses load(CompoundTag tag, HolderLookup.Provider registries) {
        TamedBosses data = new TamedBosses();
        for (Tag t : tag.getList("bosses", Tag.TAG_COMPOUND)) {
            CompoundTag b = (CompoundTag) t;
            Boss boss = new Boss(
                    b.getUUID("owner"),
                    ResourceLocation.parse(b.getString("type")),
                    Component.Serializer.fromJson(b.getString("name"), registries),
                    b.getCompound("entity"),
                    b.getInt("generation"),
                    b.getBoolean("stored"),
                    b.getLong("readyAt")
            );
            CompoundTag at = b.getCompound("at");
            if (!at.isEmpty()) {
                boss.level = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(at.getString("level")));
                boss.pos = new Vec3(at.getDouble("x"), at.getDouble("y"), at.getDouble("z"));
                boss.yRot = at.getFloat("yRot");
                if (at.contains("exit")) {
                    boss.exit = at.getDouble("exit");
                }
            }
            if (b.contains("room")) {
                boss.room = b.getInt("room");
            }
            boss.open = b.getBoolean("open");
            data.bosses.put(b.getUUID("uuid"), boss);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        bosses.forEach((id, boss) -> {
            CompoundTag b = new CompoundTag();
            b.putUUID("uuid", id);
            b.putUUID("owner", boss.owner);
            b.putString("type", boss.type.toString());
            b.putString("name", Component.Serializer.toJson(boss.name, registries));
            b.put("entity", boss.nbt);
            b.putInt("generation", boss.generation);
            b.putBoolean("stored", boss.stored);
            b.putLong("readyAt", boss.readyAt);
            CompoundTag at = new CompoundTag();
            at.putString("level", boss.level.location().toString());
            at.putDouble("x", boss.pos.x);
            at.putDouble("y", boss.pos.y);
            at.putDouble("z", boss.pos.z);
            at.putFloat("yRot", boss.yRot);
            at.putDouble("exit", boss.exit);
            b.put("at", at);
            b.putInt("room", boss.room);
            b.putBoolean("open", boss.open);
            list.add(b);
        });
        tag.put("bosses", list);
        return tag;
    }
}
