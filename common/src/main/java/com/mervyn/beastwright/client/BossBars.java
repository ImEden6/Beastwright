package com.mervyn.beastwright.client;

import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BossBars {

    static final int WIDTH = 224;
    static final int HEIGHT = 28;
    static final int FILL_WIDTH = 182;
    static final int FILL_HEIGHT = 7;
    private static final int FILL_X = (WIDTH - FILL_WIDTH) / 2;
    private static final int FILL_Y = 12;
    private static final int VANILLA_STEP = 19;
    public static final int GAP = 3;
    public static final int EXTRA_STEP = HEIGHT - VANILLA_STEP;
    private static final Map<UUID, LairBoss> OWNERS = new HashMap<>();

    public static boolean draw(GuiGraphics graphics, BossEvent bar, int x, int top) {
        LairBoss boss = OWNERS.get(bar.getId());
        if (boss == null) {
            return false;
        }
        int y = top + GAP;
        ResourceLocation art = boss.barArt().withPrefix("textures/gui/sprites/boss_bar/");
        graphics.blit(art.withSuffix(".png"), x - FILL_X, y - FILL_Y, 0.0f, 0.0f, WIDTH, HEIGHT, WIDTH, HEIGHT);
        if (bar.getProgress() > 0.0f) {
            int health = 1 + Mth.floor(bar.getProgress() * (FILL_WIDTH - 1));
            graphics.blit(art.withSuffix("_fill.png"), x, y, 0.0f, 0.0f, health, FILL_HEIGHT, FILL_WIDTH, FILL_HEIGHT);
        }
        return true;
    }

    public static void tick(ClientLevel level) {
        OWNERS.clear();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LairBoss boss) {
                boss.barId().ifPresent(id -> OWNERS.put(id, boss));
            }
        }
    }

    public static boolean shows(BossEvent bar) {
        LairBoss boss = OWNERS.get(bar.getId());
        return boss == null || boss.fighting();
    }
}
