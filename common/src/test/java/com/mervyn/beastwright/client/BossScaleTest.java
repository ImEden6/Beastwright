package com.mervyn.beastwright.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BossScaleTest {

    private static final Path BOSSES = Path.of("src/main/resources/data/beastwright/tags/entity_types/bosses.json");

    @Test
    void everyBossHasAScale() throws IOException {
        Set<String> bosses = JsonParser.parseString(Files.readString(BOSSES)).getAsJsonObject().getAsJsonArray("values").asList().stream()
                .map(JsonElement::getAsString)
                .map(id -> id.substring(id.indexOf(':') + 1))
                .collect(Collectors.toSet());
        assertEquals(bosses, BossScale.SCALES.keySet());
    }
}
