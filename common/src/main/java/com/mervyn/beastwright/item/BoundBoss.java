package com.mervyn.beastwright.item;

import com.mervyn.beastwright.lair.TamedBosses;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.UUID;

public record BoundBoss(UUID boss, int generation, Component name, ResourceLocation type, Status status, int minutes) {

    public enum Status implements StringRepresentable {
        STORED, OUT, REPAIRING, DEAD;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<BoundBoss> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("boss").forGetter(BoundBoss::boss),
            Codec.INT.fieldOf("generation").forGetter(BoundBoss::generation),
            ComponentSerialization.CODEC.fieldOf("name").forGetter(BoundBoss::name),
            ResourceLocation.CODEC.fieldOf("type").forGetter(BoundBoss::type),
            StringRepresentable.fromEnum(Status::values).fieldOf("status").forGetter(BoundBoss::status),
            Codec.INT.fieldOf("minutes").forGetter(BoundBoss::minutes)
    ).apply(i, BoundBoss::new));

    private static final StreamCodec<ByteBuf, Status> STATUS_STREAM_CODEC = ByteBufCodecs.idMapper(i -> Status.values()[i], Status::ordinal);

    public static final StreamCodec<RegistryFriendlyByteBuf, BoundBoss> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, BoundBoss::boss,
            ByteBufCodecs.VAR_INT, BoundBoss::generation,
            ComponentSerialization.STREAM_CODEC, BoundBoss::name,
            ResourceLocation.STREAM_CODEC, BoundBoss::type,
            STATUS_STREAM_CODEC, BoundBoss::status,
            ByteBufCodecs.VAR_INT, BoundBoss::minutes,
            BoundBoss::new
    );

    public static BoundBoss of(UUID id, MinecraftServer server) {
        TamedBosses.Boss record = TamedBosses.get(server).boss(id);
        return new BoundBoss(id, record.generation(), record.name(), record.type(), Status.OUT, 0).refreshed(server);
    }

    public BoundBoss refreshed(MinecraftServer server) {
        TamedBosses.Boss record = TamedBosses.get(server).boss(boss);
        if (record == null || record.generation() != generation) {
            return new BoundBoss(boss, generation, name, type, Status.DEAD, 0);
        }
        long left = record.readyAt() - server.overworld().getGameTime();
        Status now = !record.stored() ? Status.OUT : left > 0 ? Status.REPAIRING : Status.STORED;
        int wait = now == Status.REPAIRING ? Mth.positiveCeilDiv((int) left, 1200) : 0;
        return new BoundBoss(boss, generation, record.name(), type, now, wait);
    }
}
