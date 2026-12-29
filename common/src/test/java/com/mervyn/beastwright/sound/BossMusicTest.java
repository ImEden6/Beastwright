package com.mervyn.beastwright.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossMusicTest {

    @Test
    void everyBossHasMusic() throws IOException, URISyntaxException {
        List<String> music = sounds().keySet().stream().filter(name -> name.startsWith("music.")).sorted().toList();
        Path loot = Path.of(getClass().getResource("/data/beastwright/loot_table/lair").toURI());
        try (var lairs = Files.list(loot)) {
            assertEquals(lairs.filter(lair -> Files.exists(lair.resolve("boss.json"))).map(lair -> "music." + lair.getFileName()).sorted().toList(), music);
        }
    }

    @Test
    void everyTrackStreamsAndIsCredited() throws IOException {
        String credits;
        try (var in = getClass().getResourceAsStream("/assets/beastwright/sounds/music/credits.txt")) {
            credits = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (var event : sounds().entrySet()) {
            if (event.getKey().startsWith("music.")) {
                for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                    String name = sound.getAsJsonObject().get("name").getAsString();
                    assertTrue(sound.getAsJsonObject().get("stream").getAsBoolean(), name);
                    assertTrue(credits.contains("\n" + name.substring("beastwright:music/".length()) + ".ogg: "), name + " has no credit");
                }
            }
        }
    }

    private JsonObject sounds() throws IOException {
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/assets/beastwright/sounds.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }
}
