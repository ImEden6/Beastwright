package com.mervyn.beastwright.lair;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairMapTest {

    private static final String TAGS = "/data/beastwright/tags/worldgen/structure/";

    @Test
    void everyLairIsOnOneKindOfMapAndHasANameAndAMark() throws IOException {
        List<String> mapped = new ArrayList<>(tag("lair_map/surface"));
        mapped.addAll(tag("lair_map/underground"));
        List<String> lairs = tag("lairs");
        assertEquals(lairs.stream().sorted().toList(), mapped.stream().sorted().toList());
        JsonObject lang = read("/assets/beastwright/lang/en_us.json");
        for (String lair : lairs) {
            String key = "structure." + lair.substring(1).replace(':', '.').replace('/', '.');
            assertTrue(lang.has(key), key + " isn't in the lang file");
            String icon = "/assets/beastwright/textures/map/decorations/" + lair.substring(lair.indexOf(':') + 1) + ".png";
            assertNotNull(LairMapTest.class.getResource(icon), icon + " is missing");
        }
    }

    private static List<String> tag(String name) throws IOException {
        return read(TAGS + name + ".json").getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
    }

    private static JsonObject read(String path) throws IOException {
        try (Reader reader = new InputStreamReader(LairMapTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
