package com.mervyn.beastwright.client.fx;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParticleDirectionTest {

    private static final Path PARTICLES = Path.of("..", "assets", "beastwright", "bedrock_particles");

    private static BedrockParticleDef load(Path file) throws IOException {
        String name = file.getFileName().toString().replace(".json", "");
        return BedrockParticleDef.parse(ResourceLocation.fromNamespaceAndPath("beastwright", name),
                JsonParser.parseString(Files.readString(file)).getAsJsonObject());
    }

    private static Vector3f jet(String effect, float yaw) throws IOException {
        return load(PARTICLES.resolve(effect + ".json")).axis().rotate(BedrockParticleEngine.facing(yaw, 0.0f));
    }

    private static void assertDirection(Vec3 expected, Vector3f actual) {
        assertEquals(0.0, expected.distanceTo(new Vec3(actual)), 0.001, () -> expected + " but was " + actual);
    }

    @Test
    void jetsTurnWithTheBoss() throws IOException {
        for (float yaw : new float[]{0, 90, 180, 270}) {
            Vec3 front = Vec3.directionFromRotation(0.0f, yaw);
            assertDirection(front, jet("rose_prism_beam", yaw));
            assertDirection(front, jet("solar_beam_burst", yaw));
            assertDirection(front, jet("amber_beam_fire", yaw));
            assertDirection(front, jet("sonic_cannon_blast", yaw));
            assertDirection(front.reverse(), jet("pneumatic_thruster_jet", yaw));
            assertDirection(Vec3.directionFromRotation(0.0f, yaw + 90.0f), jet("amber_beam_fire_side", yaw));
        }
    }

    @Test
    void pitchedLanceMatchesItsRenderer() {
        for (float yaw : new float[]{0, 90, 180, 270}) {
            PoseStack pose = new PoseStack();
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(35.0f));
            pose.mulPose(Axis.YP.rotationDegrees(180.0f));
            Vector3f drawn = pose.last().pose().transformDirection(new Vector3f(0, 0, -1));
            Vector3f jet = new Vector3f(0, 0, -1).rotate(BedrockParticleEngine.facing(yaw, 35.0f));
            assertDirection(Vec3.directionFromRotation(35.0f, yaw), drawn);
            assertDirection(new Vec3(drawn), jet);
        }
    }
}
