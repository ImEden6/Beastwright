package com.mervyn.beastwright.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossMusicTest {

    @Test
    void everyBossHasOneTheme() throws IOException, URISyntaxException {
        List<String> themed = new ArrayList<>();
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/assets/beastwright/boss_music.json"), StandardCharsets.UTF_8)) {
            for (JsonElement theme : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("themes")) {
                theme.getAsJsonObject().getAsJsonArray("bosses").forEach(boss -> themed.add(boss.getAsString()));
            }
        }
        Path loot = Path.of(getClass().getResource("/data/beastwright/loot_tables/lair").toURI());
        try (var lairs = Files.list(loot)) {
            List<String> bosses = lairs.filter(lair -> Files.exists(lair.resolve("boss.json"))).map(lair -> "beastwright:" + lair.getFileName()).sorted().toList();
            assertEquals(bosses, themed.stream().sorted().toList());
        }
    }

    @Test
    void everyTrackIsThereAndCredited() throws IOException {
        String credits;
        try (var in = getClass().getResourceAsStream("/assets/beastwright/music/credits.txt")) {
            credits = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/assets/beastwright/boss_music.json"), StandardCharsets.UTF_8)) {
            for (JsonElement theme : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("themes")) {
                for (JsonElement track : theme.getAsJsonObject().getAsJsonArray("tracks")) {
                    String file = track.getAsString().substring("beastwright:".length()) + ".mp3";
                    assertNotNull(getClass().getResource("/assets/beastwright/music/" + file), file);
                    assertTrue(credits.contains("\n" + file + ": "), file + " has no credit");
                }
            }
        }
    }
}
