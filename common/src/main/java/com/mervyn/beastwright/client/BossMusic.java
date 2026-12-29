package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public class BossMusic {

    public static final String OPTION_KEY = "soundCategory_" + Constants.MOD_ID + "_boss_music";
    public static final OptionInstance<Double> VOLUME = new OptionInstance<>(
            "options.beastwright.boss_music",
            OptionInstance.cachedConstantTooltip(Component.translatable("options.beastwright.boss_music.tooltip")),
            (caption, value) -> value == 0.0
                    ? Options.genericValueLabel(caption, CommonComponents.OPTION_OFF)
                    : Component.translatable("options.percent_value", caption, (int) (value * 100.0)),
            OptionInstance.UnitDouble.INSTANCE, 1.0, value -> {});
    private static final int FADE_TICKS = 30;

    @Nullable
    private static LairBoss boss;
    @Nullable
    private static Track track;

    public static void tick(Minecraft mc) {
        if (boss == null || boss.level() != mc.level || boss.isRemoved() || !fights(boss)) {
            boss = nearest(mc.level, mc.player);
        }
        Identifier wanted = boss == null || VOLUME.get() == 0.0 ? null : BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()).withPrefix("music.");
        boolean playing = playing();
        if (playing) {
            track.wanted = track.getIdentifier().equals(wanted);
        }
        if (wanted != null && !(playing && track.wanted)) {
            track = new Track(wanted);
            mc.getSoundManager().play(track);
        }
    }

    public static boolean playing() {
        return track != null && Minecraft.getInstance().getSoundManager().isActive(track);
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

    private static class Track extends AbstractTickableSoundInstance {

        private boolean wanted = true;
        private float fade = 1.0f;

        // MASTER, because the Music slider and vanilla's own music fade would turn this down too
        private Track(Identifier event) {
            super(SoundEvent.createVariableRangeEvent(event), SoundSource.MASTER, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = VOLUME.get().floatValue();
        }

        @Override
        public void tick() {
            fade = Mth.approach(fade, wanted ? 1.0f : 0.0f, 1.0f / FADE_TICKS);
            volume = fade * VOLUME.get().floatValue();
            if (fade == 0.0f) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
