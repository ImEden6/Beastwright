package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TamedBosses extends SavedData {

    public static final int NO_ROOM = -1;
    private static final double USUAL_EXIT = 5.0;
    public static final Codec<TamedBosses> CODEC = Codec.mapPair(UUIDUtil.CODEC.fieldOf("uuid"), Boss.CODEC).codec().listOf().fieldOf("bosses").codec()
            .xmap(TamedBosses::new, data -> data.bosses.entrySet().stream().map(e -> Pair.of(e.getKey(), e.getValue())).toList());
    public static final SavedDataType<TamedBosses> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "tamed_bosses"), TamedBosses::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private record Place(ResourceKey<Level> level, double x, double y, double z, float yRot, double exit) {

        private static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
                Level.RESOURCE_KEY_CODEC.fieldOf("level").forGetter(Place::level),
                Codec.DOUBLE.fieldOf("x").forGetter(Place::x),
                Codec.DOUBLE.fieldOf("y").forGetter(Place::y),
                Codec.DOUBLE.fieldOf("z").forGetter(Place::z),
                Codec.FLOAT.fieldOf("yRot").forGetter(Place::yRot),
                Codec.DOUBLE.optionalFieldOf("exit", USUAL_EXIT).forGetter(Place::exit)
        ).apply(i, Place::new));
    }

    public static class Boss {

        private static final MapCodec<Boss> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(b -> b.owner),
                Identifier.CODEC.fieldOf("type").forGetter(b -> b.type),
                ComponentSerialization.CODEC.fieldOf("name").forGetter(b -> b.name),
                CompoundTag.CODEC.fieldOf("entity").forGetter(b -> b.nbt),
                Codec.INT.fieldOf("generation").forGetter(b -> b.generation),
                Codec.BOOL.fieldOf("stored").forGetter(b -> b.stored),
                Codec.LONG.fieldOf("readyAt").forGetter(b -> b.readyAt),
                Place.CODEC.fieldOf("at").forGetter(b -> new Place(b.level, b.pos.x, b.pos.y, b.pos.z, b.yRot, b.exit)),
                Codec.INT.optionalFieldOf("room", NO_ROOM).forGetter(b -> b.room),
                Codec.BOOL.optionalFieldOf("open", false).forGetter(b -> b.open)
        ).apply(i, Boss::new));

        private final UUID owner;
        private final Identifier type;
        private Component name;
        private CompoundTag nbt;
        private int generation;
        private boolean stored;
        private long readyAt;
        private ResourceKey<Level> level = Level.OVERWORLD;
        private Vec3 pos = Vec3.ZERO;
        private float yRot;
        private double exit = USUAL_EXIT;
        private int room = NO_ROOM;
        private boolean open;

        private Boss(UUID owner, Identifier type, Component name, CompoundTag nbt, int generation, boolean stored, long readyAt) {
            this.owner = owner;
            this.type = type;
            this.name = name;
            this.nbt = nbt;
            this.generation = generation;
            this.stored = stored;
            this.readyAt = readyAt;
        }

        private Boss(UUID owner, Identifier type, Component name, CompoundTag nbt, int generation, boolean stored, long readyAt, Place at, int room, boolean open) {
            this(owner, type, name, nbt, generation, stored, readyAt);
            this.level = at.level;
            this.pos = new Vec3(at.x, at.y, at.z);
            this.yRot = at.yRot;
            this.exit = at.exit;
            this.room = room;
            this.open = open;
        }

        public UUID owner() {
            return owner;
        }

        public Identifier type() {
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

    private TamedBosses() {
    }

    private TamedBosses(List<Pair<UUID, Boss>> saved) {
        saved.forEach(b -> bosses.put(b.getFirst(), b.getSecond()));
    }

    public static TamedBosses get(MinecraftServer server) {
        return get(server.overworld().getDataStorage());
    }

    public static TamedBosses get(SavedDataStorage storage) {
        return storage.computeIfAbsent(TYPE);
    }

    @Nullable
    public Boss boss(UUID id) {
        return bosses.get(id);
    }

    public void bind(LairKeeper keeper) {
        CompoundTag nbt = save(keeper);
        Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(keeper.getType());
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
        snapshot(keeper, save(keeper));
        boss.stored = true;
        keeper.discard();
        setDirty();
    }

    public void breakDown(LairKeeper keeper) {
        Boss boss = bosses.get(keeper.getUUID());
        if (boss == null || stale(keeper)) {
            return;
        }
        CompoundTag nbt = save(keeper);
        nbt.putFloat("Health", keeper.getMaxHealth());
        nbt.remove("active_effects");
        seen(keeper);
        boss.nbt = nbt;
        boss.stored = true;
        MinecraftServer server = keeper.level().getServer();
        int minutes = BWConfig.get().repairMinutes();
        boss.readyAt = server.overworld().getGameTime() + (long) minutes * SharedConstants.TICKS_PER_MINUTE;
        setDirty();
        ServerPlayer owner = server.getPlayerList().getPlayer(boss.owner);
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("message.beastwright.keeper.broke_down", boss.name, minutes));
        }
    }

    public boolean release(UUID id, ServerLevel level, Vec3 pos, float yRot) {
        Boss boss = bosses.get(id);
        if (!(BuiltInRegistries.ENTITY_TYPE.getValue(boss.type).create(level, EntitySpawnReason.LOAD) instanceof LairKeeper keeper)) {
            return false;
        }
        CompoundTag nbt = boss.nbt.copy();
        nbt.remove("Flying");
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(keeper.problemPath(), Constants.LOG)) {
            keeper.load(TagValueInput.create(problems, level.registryAccess(), nbt));
        }
        keeper.snapTo(pos.x, pos.y, pos.z, yRot, 0.0f);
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
                snapshot(keeper, save(keeper));
                keeper.discard();
            }
        }
        boss.generation++;
        boss.stored = true;
        setDirty();
        return true;
    }

    private static CompoundTag save(LairKeeper keeper) {
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(keeper.problemPath(), Constants.LOG)) {
            TagValueOutput output = TagValueOutput.createWithContext(problems, keeper.registryAccess());
            keeper.saveWithoutId(output);
            return output.buildResult();
        }
    }
}
