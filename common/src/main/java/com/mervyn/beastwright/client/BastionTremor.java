package com.mervyn.beastwright.client;

import com.mervyn.beastwright.registry.BWSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class BastionTremor {

    private static final double RANGE = 24.0;
    private static final float[] WAVE = {1.0f, -0.8f, 0.6f, -0.4f, 0.25f, -0.1f, 0.0f};
    private static final float[] AHEAD = new float[WAVE.length];
    private static float applied;
    private static LocalPlayer shaken;

    public static void feel(ClientLevel level, String effect, Vec3 at) {
        float size = switch (effect) {
            case "bastion_footfall" -> 0.35f;
            case "jaw_snap_burst" -> 0.7f;
            case "spire_beacon_pulse" -> 1.0f;
            case "quake_shockwave", "spire_spark_burst" -> 1.5f;
            default -> 0.0f;
        };
        if (size == 0.0f) {
            return;
        }
        if (effect.equals("bastion_footfall")) {
            level.playLocalSound(at.x, at.y, at.z, BWSounds.LIGHTHOUSE_BASTION_STEP.get(), SoundSource.HOSTILE, 1.5f, 1.0f, false);
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gui.screen() != null || player.isSpectator()) {
            return;
        }
        double away = Math.hypot(at.x - player.getX(), at.z - player.getZ());
        float strength = size * (float) Math.max(0.0, 1.0 - away / RANGE) * mc.options.damageTiltStrength().get().floatValue();
        for (int i = 0; i < WAVE.length; i++) {
            if (Math.abs(strength * WAVE[i]) > Math.abs(AHEAD[i])) {
                AHEAD[i] = strength * WAVE[i];
            }
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != shaken) {
            shaken = player;
            applied = 0.0f;
        }
        float offset = mc.gui.screen() == null ? AHEAD[0] : 0.0f;
        System.arraycopy(AHEAD, 1, AHEAD, 0, AHEAD.length - 1);
        if (player != null && offset != applied) {
            float pitch = Mth.clamp(player.getXRot() + offset - applied, -90.0f, 90.0f);
            applied += pitch - player.getXRot();
            player.setXRot(pitch);
        }
    }
}
