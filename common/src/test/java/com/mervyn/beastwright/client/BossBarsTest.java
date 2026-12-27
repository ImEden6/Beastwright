package com.mervyn.beastwright.client;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BossBarsTest {

    @Test
    void everyBossHasItsOwnBar() throws IOException, URISyntaxException {
        List<String> bars = new ArrayList<>(List.of("kintsugi_serpent_stage2"));
        try (var lairs = Files.list(Path.of(getClass().getResource("/data/beastwright/loot_tables/lair").toURI()))) {
            lairs.filter(lair -> Files.exists(lair.resolve("boss.json"))).forEach(lair -> bars.add(lair.getFileName().toString()));
        }
        for (String bar : bars) {
            size(bar, BossBars.WIDTH, BossBars.HEIGHT);
            size(bar + "_fill", BossBars.FILL_WIDTH, BossBars.FILL_HEIGHT);
        }
    }

    private void size(String name, int width, int height) throws IOException {
        URL file = getClass().getResource("/assets/beastwright/textures/gui/sprites/boss_bar/" + name + ".png");
        assertNotNull(file, name + " has no picture");
        BufferedImage image = ImageIO.read(file);
        assertEquals(width + "x" + height, image.getWidth() + "x" + image.getHeight(), name);
    }
}
