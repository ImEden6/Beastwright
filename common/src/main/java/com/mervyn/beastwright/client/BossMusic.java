package com.mervyn.beastwright.client;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.List;
import java.util.Optional;

public class BossMusic extends SimplePreparableReloadListener<List<BossMusic.Theme>> {

    public static final BossMusic INSTANCE = new BossMusic();
    private static final ResourceLocation FILE = new ResourceLocation(Constants.MOD_ID, "boss_music.json");

    public record Theme(List<EntityType<?>> bosses, List<ResourceLocation> tracks) {
        public static final Codec<Theme> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().fieldOf("bosses").forGetter(Theme::bosses),
                ResourceLocation.CODEC.listOf().fieldOf("tracks").forGetter(Theme::tracks)
        ).apply(i, Theme::new));
        public static final Codec<List<Theme>> LIST_CODEC = CODEC.listOf().fieldOf("themes").codec();
    }

    private volatile List<Theme> themes = List.of();
    @Nullable
    private LairBoss boss;

    public static ResourceLocation file(ResourceLocation track) {
        return track.withPath(path -> "music/" + path + ".mp3");
    }

    @Override
    protected List<Theme> prepare(ResourceManager manager, ProfilerFiller profiler) {
        try (Reader reader = manager.openAsReader(FILE)) {
            return Util.getOrThrow(Theme.LIST_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)), IllegalStateException::new).stream()
                    .map(theme -> new Theme(theme.bosses(), theme.tracks().stream().filter(track -> manager.getResource(file(track)).isPresent()).toList()))
                    .filter(theme -> !theme.tracks().isEmpty())
                    .toList();
        } catch (Exception e) {
            Constants.LOG.warn("Failed to load {}: {}", FILE, e.getMessage());
            return List.of();
        }
    }

    @Override
    protected void apply(List<Theme> prepared, ResourceManager manager, ProfilerFiller profiler) {
        themes = prepared;
    }

    @Nullable
    public Theme playing() {
        Minecraft mc = Minecraft.getInstance();
        if (boss == null || boss.level() != mc.level || boss.isRemoved() || !fights(boss)) {
            boss = mc.level == null || mc.player == null ? null : nearest(mc.level, mc.player);
        }
        if (boss == null) {
            return null;
        }
        return themes.stream().filter(theme -> theme.bosses().contains(boss.getType())).findFirst().orElse(null);
    }

    @Nullable
    private static LairBoss nearest(ClientLevel level, Entity player) {
        LairBoss nearest = null;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LairBoss found && fights(found) && (nearest == null || found.distanceToSqr(player) < nearest.distanceToSqr(player))) {
                nearest = found;
            }
        }
        return nearest;
    }

    private static boolean fights(LairBoss boss) {
        return boss.fighting() && boss.isAlive();
    }

    public static Optional<ResourceLocation> track(String song) {
        return INSTANCE.themes.stream().flatMap(theme -> theme.tracks().stream()).filter(track -> song.equals("music/" + track + ".mp3")).findFirst();
    }

    public static InputStream open(ResourceLocation track) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(file(track))) {
            return new ByteArrayInputStream(in.readAllBytes());
        }
    }
}
