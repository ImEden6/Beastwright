package com.mervyn.beastwright.lair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HeartState {

    public static final BoundingBox DEFAULT_ARENA = new BoundingBox(-8, 1, -8, 8, 9, 8);
    public static final BlockPos DEFAULT_SPAWN = new BlockPos(0, 2, 0);

    public static class Boss {
        private final Identifier type;
        @Nullable
        private UUID uuid;
        private boolean resolved;

        public Boss(Identifier type, @Nullable UUID uuid, boolean resolved) {
            this.type = type;
            this.uuid = uuid;
            this.resolved = resolved;
        }

        public Identifier type() {
            return type;
        }

        @Nullable
        public UUID uuid() {
            return uuid;
        }

        public void bind(@Nullable UUID uuid) {
            this.uuid = uuid;
        }

        public boolean resolved() {
            return resolved;
        }

        public void resolve() {
            resolved = true;
        }
    }

    private final List<Boss> bosses = new ArrayList<>();
    private BoundingBox arena = DEFAULT_ARENA;
    private BlockPos spawn = DEFAULT_SPAWN;
    private boolean spawned;
    private boolean defeated;
    private int absent;
    private int returning = -1;

    public List<Boss> bosses() {
        return bosses;
    }

    public BoundingBox arena() {
        return arena;
    }

    public BlockPos spawn() {
        return spawn;
    }

    public BoundingBox arena(Rotation rotation) {
        BlockPos min = new BlockPos(arena.minX(), arena.minY(), arena.minZ()).rotate(rotation);
        BlockPos max = new BlockPos(arena.maxX(), arena.maxY(), arena.maxZ()).rotate(rotation);
        return BoundingBox.fromCorners(min, max);
    }

    public BlockPos spawn(Rotation rotation) {
        return spawn.rotate(rotation);
    }

    public void configure(List<Identifier> types, BoundingBox arena, BlockPos spawn) {
        bosses.clear();
        types.forEach(type -> bosses.add(new Boss(type, null, false)));
        this.arena = arena;
        this.spawn = spawn;
        spawned = false;
        defeated = false;
        absent = 0;
        returning = -1;
    }

    public boolean spawned() {
        return spawned;
    }

    public void setSpawned(boolean spawned) {
        this.spawned = spawned;
    }

    public boolean defeated() {
        return defeated;
    }

    public void setDefeated(boolean defeated) {
        this.defeated = defeated;
    }

    public boolean allResolved() {
        return bosses.stream().allMatch(Boss::resolved);
    }

    public int absent() {
        return absent;
    }

    public void setAbsent(int absent) {
        this.absent = absent;
    }

    public int returning() {
        return returning;
    }

    public void setReturning(int returning) {
        this.returning = returning;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Boss boss : bosses) {
            CompoundTag b = new CompoundTag();
            b.putString("type", boss.type.toString());
            if (boss.uuid != null) {
                b.store("uuid", UUIDUtil.CODEC, boss.uuid);
            }
            b.putBoolean("resolved", boss.resolved);
            list.add(b);
        }
        tag.put("bosses", list);
        tag.putIntArray("arena", new int[]{arena.minX(), arena.minY(), arena.minZ(), arena.maxX(), arena.maxY(), arena.maxZ()});
        tag.putIntArray("spawn", new int[]{spawn.getX(), spawn.getY(), spawn.getZ()});
        tag.putBoolean("spawned", spawned);
        tag.putBoolean("defeated", defeated);
        tag.putInt("absent", absent);
        tag.putInt("returning", returning);
        return tag;
    }

    public static HeartState load(CompoundTag tag) {
        HeartState state = new HeartState();
        for (Tag t : tag.getListOrEmpty("bosses")) {
            CompoundTag b = (CompoundTag) t;
            state.bosses.add(new Boss(
                    Identifier.parse(b.getStringOr("type", "")),
                    b.read("uuid", UUIDUtil.CODEC).orElse(null),
                    b.getBooleanOr("resolved", false)
            ));
        }
        int[] a = tag.getIntArray("arena").orElse(new int[0]);
        if (a.length == 6) {
            state.arena = new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
        }
        int[] s = tag.getIntArray("spawn").orElse(new int[0]);
        if (s.length == 3) {
            state.spawn = new BlockPos(s[0], s[1], s[2]);
        }
        state.spawned = tag.getBooleanOr("spawned", false);
        state.defeated = tag.getBooleanOr("defeated", false);
        state.absent = tag.getIntOr("absent", 0);
        state.returning = tag.getIntOr("returning", -1);
        return state;
    }
}
