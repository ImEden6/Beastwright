package com.mervyn.beastwright.client;

import com.mervyn.beastwright.entity.LairBoss;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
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

    public static boolean draw(GuiGraphicsExtractor graphics, BossEvent bar, int x, int top) {
        LairBoss boss = OWNERS.get(bar.getId());
        if (boss == null) {
            return false;
        }
        int y = top + GAP;
        Identifier art = boss.barArt().withPrefix("boss_bar/");
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, art, x - FILL_X, y - FILL_Y, WIDTH, HEIGHT);
        int health = Mth.lerpDiscrete(bar.getProgress(), 0, FILL_WIDTH);
        if (health > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, art.withSuffix("_fill"), FILL_WIDTH, FILL_HEIGHT, 0, 0, x, y, health, FILL_HEIGHT);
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
