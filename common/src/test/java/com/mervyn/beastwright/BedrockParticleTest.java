package com.mervyn.beastwright;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.client.fx.BedrockParticleDef;
import com.mervyn.beastwright.client.fx.MolangExpr;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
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

    private static BedrockParticleDef shape(String kind, String body) {
        String json = """
                {"particle_effect": {"description": {"basic_render_parameters": {"texture": "textures/particle/test"}},
                "components": {"minecraft:emitter_shape_%s": {"radius": 2, %s}}}}""".formatted(kind, body);
        return BedrockParticleDef.parse(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "test"), JsonParser.parseString(json).getAsJsonObject());
    }

    @Test
    void radialDirectionsFollowTheSpawnPoint() {
        RandomSource rng = RandomSource.create(7);
        Quaternionf turned = new Quaternionf().rotationY(1.3f);
        for (String kind : List.of("sphere", "disc")) {
            BedrockParticleDef out = shape(kind, "\"surface_only\": true, \"direction\": \"outwards\"");
            BedrockParticleDef in = shape(kind, "\"surface_only\": true, \"direction\": \"inwards\"");
            for (int i = 0; i < 200; i++) {
                Vector3d spawn = out.spawnPoint(rng);
                Vector3f away = new Vector3f().set(spawn).normalize();
                assertEquals(1.0f, out.launchDirection(spawn, turned, CTX).dot(away), 1e-3f);
                assertEquals(-1.0f, in.launchDirection(spawn, turned, CTX).dot(away), 1e-3f);
            }
        }
    }

    @Test
    void radialFromTheCentreGoesSomewhereRandom() {
        BedrockParticleDef def = shape("sphere", "\"direction\": \"outwards\"");
        RandomSource rng = RandomSource.create(7);
        MolangExpr.Context ctx = new MolangExpr.Context() {
            @Override
            public float random(float min, float max) {
                return min + rng.nextFloat() * (max - min);
            }

            @Override
            public float age() {
                return 0.0f;
            }

            @Override
            public float lifetime() {
                return 1.0f;
            }

            @Override
            public float random3() {
                return 0.5f;
            }
        };
        Vector3f first = def.launchDirection(new Vector3d(), new Quaternionf(), ctx);
        Vector3f second = def.launchDirection(new Vector3d(), new Quaternionf(), ctx);
        assertEquals(1.0f, first.length(), 1e-3f);
        assertTrue(first.distance(second) > 0.01f);
    }

    @Test
    void surfaceOnlyStartsOnTheEdge() {
        RandomSource rng = RandomSource.create(7);
        for (String kind : List.of("sphere", "disc")) {
            BedrockParticleDef shell = shape(kind, "\"surface_only\": true, \"direction\": \"outwards\"");
            BedrockParticleDef filled = shape(kind, "\"direction\": \"outwards\"");
            double nearest = 2.0;
            for (int i = 0; i < 200; i++) {
                assertEquals(2.0, shell.spawnPoint(rng).length(), 1e-6);
                double r = filled.spawnPoint(rng).length();
                assertTrue(r <= 2.0 + 1e-6);
                nearest = Math.min(nearest, r);
            }
            assertTrue(nearest < 1.0);
        }
    }

    @Test
    void vectorDirectionIgnoresTheSpawnPoint() {
        BedrockParticleDef def = shape("sphere", "\"offset\": [0, 1, 0], \"direction\": [1, 0, -1]");
        float h = (float) Math.sqrt(0.5);
        Vector3f dir = def.launchDirection(new Vector3d(0, 2, 0), new Quaternionf(), CTX);
        assertEquals(0.0f, dir.distance(-h, 0, -h), 1e-4f);
        Vector3f turned = def.launchDirection(new Vector3d(0, 2, 0), new Quaternionf().rotationY((float) Math.PI), CTX);
        assertEquals(0.0f, turned.distance(h, 0, h), 1e-4f);
        assertEquals(0.0f, def.shapeOffset().length());
    }

    @Test
    void radialShapesKeepTheirOffset() {
        assertEquals(-2.5f, shape("disc", "\"offset\": [0, -2.5, 0], \"direction\": \"outwards\"").shapeOffset().y);
    }

    @Test
    void unknownDirectionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> shape("sphere", "\"direction\": \"sideways\""));
    }
}
