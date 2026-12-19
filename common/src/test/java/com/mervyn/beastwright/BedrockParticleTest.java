package com.mervyn.beastwright;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.client.fx.BedrockParticleDef;
import com.mervyn.beastwright.client.fx.MolangExpr;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockParticleTest {

    private static final MolangExpr.Context CTX = new MolangExpr.Context() {
        @Override
        public float random(float min, float max) {
            return (min + max) * 0.5f;
        }

        @Override
        public float age() {
            return 0.25f;
        }

        @Override
        public float lifetime() {
            return 1.0f;
        }

        @Override
        public float random3() {
            return 0.75f;
        }
    };

    @Test
    void molangArithmeticAndPrecedence() {
        assertEquals(14.0f, MolangExpr.parse("2 + 3 * 4").eval(CTX), 1e-4f);
        assertEquals(20.0f, MolangExpr.parse("(2 + 3) * 4").eval(CTX), 1e-4f);
        assertEquals(-3.0f, MolangExpr.parse("-5 + +2").eval(CTX), 1e-4f);
        assertEquals(0.0f, MolangExpr.parse("10 / 0").eval(CTX), 1e-4f);
        assertEquals(42.5f, MolangExpr.constant(42.5f).eval(CTX), 1e-4f);
    }

    @Test
    void molangVariablesAndFunctions() {
        assertEquals(0.25f, MolangExpr.parse("variable.particle_age").eval(CTX), 1e-4f);
        assertEquals(0.25f, MolangExpr.parse("v.particle_age").eval(CTX), 1e-4f);
        assertEquals(1.0f, MolangExpr.parse("variable.particle_lifetime").eval(CTX), 1e-4f);
        assertEquals(1.0f, MolangExpr.parse("v.particle_lifetime").eval(CTX), 1e-4f);
        assertEquals(0.75f, MolangExpr.parse("variable.particle_random_3").eval(CTX), 1e-4f);
        assertEquals(0.75f, MolangExpr.parse("v.particle_random_3").eval(CTX), 1e-4f);
        assertEquals(3.0f, MolangExpr.parse("math.random(1.5, 4.5)").eval(CTX), 1e-4f);
        assertEquals(0.195f, MolangExpr.parse("math.lerp(0.24, 0.06, variable.particle_age / variable.particle_lifetime)").eval(CTX), 1e-4f);

        float expected = (0.24f + (0.06f - 0.24f) * 0.25f) * (1.0f + (0.75f - 0.5f) * 0.35f);
        assertEquals(expected, MolangExpr.parse("(math.lerp(0.24, 0.06, variable.particle_age / variable.particle_lifetime)) * (1 + (variable.particle_random_3 - 0.5) * 0.35)").eval(CTX), 1e-4f);
    }

    @Test
    void molangRejectsUnknownTokens() {
        assertThrows(IllegalArgumentException.class, () -> MolangExpr.parse(""));
        assertThrows(IllegalArgumentException.class, () -> MolangExpr.parse("(1 + 2"));
        assertThrows(IllegalArgumentException.class, () -> MolangExpr.parse("math.sin(1)"));
        assertThrows(IllegalArgumentException.class, () -> MolangExpr.parse("variable.unknown"));
    }

    @Test
    void parsesAll192BedrockParticles() throws IOException {
        Path dir = Path.of("assets/beastwright/bedrock_particles");
        if (!Files.isDirectory(dir)) {
            dir = Path.of("../assets/beastwright/bedrock_particles");
        }
        assertTrue(Files.isDirectory(dir), "Missing bedrock_particles directory: " + dir.toAbsolutePath());

        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        assertEquals(192, files.size(), "Expected 192 bedrock particle JSONs");

        List<String> failures = new ArrayList<>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            String base = name.substring(0, name.length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, base);
            try {
                BedrockParticleDef def = BedrockParticleDef.parse(id, JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                assertNotNull(def.texture());
                def.maxLifetime().eval(CTX);
                def.initialSpeed().eval(CTX);
                def.drag().eval(CTX);
                def.spinRotation().eval(CTX);
                def.spinRate().eval(CTX);
                for (MolangExpr e : def.acceleration()) {
                    e.eval(CTX);
                }
                for (MolangExpr e : def.size()) {
                    e.eval(CTX);
                }
                for (MolangExpr e : def.shapeDirection()) {
                    e.eval(CTX);
                }
            } catch (Exception e) {
                failures.add(name + ": " + e.getClass().getSimpleName() + " - " + e.getMessage());
            }
        }
        assertTrue(failures.isEmpty(), "Failed to parse bedrock particles:\n" + String.join("\n", failures));
    }
}
