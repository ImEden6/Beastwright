package com.mervyn.beastwright;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mervyn.beastwright.worldgen.VaelithLoot;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaelithDataTest {

    private static final List<String> ENGINE_FILES = List.of(
            "dominion/palace",
            "dominion/necropolis",
            "dominion/scholars",
            "dominion/garrison",
            "dominion/residential",
            "celestial/necropolis",
            "celestial/garrison",
            "celestial/residential",
            "celestial/palace"
    );

    private static final Map<String, String> EXPECTED_SITE_TAGS = Map.of(
            "beastwright:victorian_dragon", "beastwright:lair/victorian_dragon",
            "beastwright:belfry_colossus", "beastwright:lair/belfry_colossus",
            "beastwright:orrery_leviathan", "beastwright:lair/orrery_leviathan",
            "beastwright:colossus_marionette", "beastwright:lair/colossus_marionette",
            "beastwright:prima_marionette", "beastwright:lair/opera_house",
            "beastwright:harlequin_marionette", "beastwright:lair/opera_house",
            "beastwright:cathedral_colossus", "beastwright:lair/cathedral_colossus",
            "beastwright:kintsugi_serpent", "beastwright:lair/kintsugi_serpent",
            "beastwright:chandelier_medusa", "beastwright:lair/chandelier_medusa",
            "beastwright:cupola_orbweaver", "beastwright:lair/cupola_orbweaver"
    );

    private static JsonObject loadJson(String path) throws IOException {
        try (InputStream in = VaelithDataTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource: " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void kingdomEngineMappingsParseAndMatchSpec() throws IOException {
        int total = 0;
        int tameable = 0;
        int untameable = 0;
        Set<String> ids = new HashSet<>();
        Map<String, String> siteTagsByEntity = new HashMap<>();

        for (String rel : ENGINE_FILES) {
            String[] parts = rel.split("/");
            String expectedTheme = parts[0];
            String expectedDistrict = parts[1];
            JsonObject obj = loadJson("data/vaelith/vaelith/kingdom_engines/" + rel + ".json");

            assertEquals(expectedDistrict, obj.get("district").getAsString(), rel);
            assertEquals(expectedTheme, obj.get("theme").getAsString(), rel);
            ResourceLocation focusTag = ResourceLocation.parse(obj.get("focus_item_tag").getAsString());
            assertEquals("vaelith", focusTag.getNamespace(), rel);

            JsonArray engines = obj.getAsJsonArray("engines");
            assertNotNull(engines, rel);
            assertFalse(engines.isEmpty(), rel);

            for (JsonElement el : engines) {
                JsonObject e = el.getAsJsonObject();
                String id = e.get("id").getAsString();
                assertTrue(ids.add(id), "Duplicate engine id: " + id);

                String entityType = ResourceLocation.parse(e.get("entity_type").getAsString()).toString();
                assertFalse(e.get("display_name").getAsString().isBlank(), id);
                String siteTag = ResourceLocation.parse(e.get("site_structure_tag").getAsString()).toString();
                ResourceLocation relic = ResourceLocation.parse(e.get("relic_item").getAsString());
                assertEquals("vaelith", relic.getNamespace(), id);
                assertTrue(e.has("tameable"), id);

                if (e.get("tameable").getAsBoolean()) {
                    tameable++;
                } else {
                    untameable++;
                }
                siteTagsByEntity.put(entityType, siteTag);
                total++;
            }
        }

        assertEquals(10, total);
        assertEquals(3, tameable);
        assertEquals(7, untameable);
        assertEquals(EXPECTED_SITE_TAGS, siteTagsByEntity);
    }

    @Test
    void kingdomEnginesEntityTagContainsAllTenBosses() throws IOException {
        JsonObject tag = loadJson("data/vaelith/tags/entity_type/kingdom_engines.json");
        assertFalse(tag.get("replace").getAsBoolean());
        JsonArray values = tag.getAsJsonArray("values");
        assertNotNull(values);
        Set<String> bosses = new HashSet<>();
        for (JsonElement el : values) {
            bosses.add(ResourceLocation.parse(el.getAsString()).toString());
        }
        assertEquals(EXPECTED_SITE_TAGS.keySet(), bosses);
    }

    @Test
    void vaelithVaultMatcherCoversExpectedTables() {
        assertTrue(VaelithLoot.isVaelithVault(ResourceLocation.parse("vaelith:chests/sealed_vault")));
        assertTrue(VaelithLoot.isVaelithVault(ResourceLocation.parse("vaelith:chests/palace_treasury")));
        assertTrue(VaelithLoot.isVaelithVault(ResourceLocation.parse("vaelith:chests/catacomb_treasury")));
        assertFalse(VaelithLoot.isVaelithVault(ResourceLocation.parse("vaelith:chests/archive")));
    }
}
