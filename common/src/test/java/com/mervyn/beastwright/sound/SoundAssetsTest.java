package com.mervyn.beastwright.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mervyn.beastwright.registry.BWSounds;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundAssetsTest {

    private static final String ASSETS = "/assets/beastwright/";

    @Test
    void everyRegisteredSoundIsListed() throws IOException {
        Set<String> fields = Arrays.stream(BWSounds.class.getFields()).map(Field::getName).collect(Collectors.toSet());
        Set<String> events = read("sounds.json").keySet().stream().map(name -> name.replace('.', '_').toUpperCase()).collect(Collectors.toSet());
        assertEquals(fields, events);
    }

    @Test
    void everySoundHasItsFilesAndSubtitle() throws IOException {
        JsonObject lang = read("lang/en_us.json");
        Set<String> vanilla;
        try (InputStream in = getClass().getResourceAsStream("/vanilla_sounds.txt")) {
            vanilla = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().collect(Collectors.toSet());
        }
        for (var event : read("sounds.json").entrySet()) {
            JsonObject body = event.getValue().getAsJsonObject();
            assertTrue(lang.has(body.get("subtitle").getAsString()), event.getKey());
            for (JsonElement sound : body.getAsJsonArray("sounds")) {
                String name = sound.getAsJsonObject().get("name").getAsString();
                if (name.startsWith("beastwright:")) {
                    assertNotNull(getClass().getResource(ASSETS + "sounds/" + name.substring(12) + ".ogg"), name);
                } else {
                    assertTrue(vanilla.contains(name.replace("minecraft:", "")), name);
                }
            }
        }
    }

    private JsonObject read(String file) throws IOException {
        try (InputStream in = getClass().getResourceAsStream(ASSETS + file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
