package com.mervyn.beastwright.client.fx;

import com.mervyn.beastwright.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BedrockParticleEngine {

    private static final Map<Integer, Map<String, Vec3>> LOCATORS = new ConcurrentHashMap<>();
    private static final List<ActiveEmitter> EMITTERS = new ArrayList<>();

    private static final class ActiveEmitter {
        final int entityId;
        final String locator;
        final BedrockParticleDef def;
        final int maxTicks;
        int ageTicks;
        float accumulator;

        ActiveEmitter(int entityId, String locator, BedrockParticleDef def) {
            this.entityId = entityId;
            this.locator = locator;
            this.def = def;
            this.maxTicks = Math.max(1, Math.round(def.activeTime() * 20.0f));
        }
    }

    private BedrockParticleEngine() {
    }

    public static void updateLocators(Entity entity, BakedGeoModel model, String... names) {
        Map<String, Vec3> map = LOCATORS.computeIfAbsent(entity.getId(), k -> new ConcurrentHashMap<>());
        for (String name : names) {
            model.getBone(name).ifPresent(bone -> {
                bone.getWorldSpaceMatrix();
                Vector3d pos = bone.getWorldPosition();
                map.put(name, new Vec3(pos.x, pos.y, pos.z));
            });
        }
    }

    public static void clearEntity(int entityId) {
        LOCATORS.remove(entityId);
    }

    public static void onKeyframe(Entity entity, String effect, String locator) {
        if (!(entity.level() instanceof ClientLevel level)) {
            return;
        }
        ResourceLocation id = effect.contains(":")
                ? ResourceLocation.parse(effect)
                : ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, effect);
        BedrockParticleDef def = BedrockParticleLoader.INSTANCE.get(id);
        if (def == null) {
            return;
        }
        Vec3 pos = resolvePos(entity, locator);
        if (def.instantCount() > 0) {
            for (int i = 0; i < def.instantCount(); i++) {
                spawnOne(level, pos, def);
            }
        }
        if (def.steadyRate() > 0.0f) {
            EMITTERS.add(new ActiveEmitter(entity.getId(), locator, def));
        }
    }

    public static void tick(ClientLevel level) {
        Iterator<ActiveEmitter> it = EMITTERS.iterator();
        while (it.hasNext()) {
            ActiveEmitter e = it.next();
            Entity entity = level.getEntity(e.entityId);
            if (entity == null || !entity.isAlive() || e.ageTicks++ >= e.maxTicks) {
                it.remove();
                continue;
            }
            Vec3 pos = resolvePos(entity, e.locator);
            e.accumulator += e.def.steadyRate() / 20.0f;
            int toSpawn = (int) e.accumulator;
            e.accumulator -= toSpawn;
            for (int i = 0; i < toSpawn; i++) {
                spawnOne(level, pos, e.def);
            }
        }
    }

    private static Vec3 resolvePos(Entity entity, String locator) {
        Map<String, Vec3> map = LOCATORS.get(entity.getId());
        if (map != null) {
            Vec3 p = map.get(locator);
            if (p != null && p.lengthSqr() > 0.0001) {
                return p;
            }
        }
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static void spawnOne(ClientLevel level, Vec3 origin, BedrockParticleDef def) {
        RandomSource rng = level.random;
        double ox = 0, oy = 0, oz = 0;
        if ("sphere".equals(def.shape()) && def.shapeRadius() > 0) {
            double r = rng.nextDouble() * def.shapeRadius();
            double theta = rng.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(2.0 * rng.nextDouble() - 1.0);
            ox = r * Math.sin(phi) * Math.cos(theta);
            oy = r * Math.cos(phi);
            oz = r * Math.sin(phi) * Math.sin(theta);
        } else if ("disc".equals(def.shape()) && def.shapeRadius() > 0) {
            double r = Math.sqrt(rng.nextDouble()) * def.shapeRadius();
            double theta = rng.nextDouble() * Math.PI * 2.0;
            ox = r * Math.cos(theta);
            oz = r * Math.sin(theta);
        }

        MolangExpr.Context ctx = new MolangExpr.Context() {
            final float r3 = rng.nextFloat();

            @Override
            public float random(float min, float max) {
                return min >= max ? min : min + rng.nextFloat() * (max - min);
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
                return r3;
            }
        };

        double dx = def.shapeDirection()[0].eval(ctx);
        double dy = def.shapeDirection()[1].eval(ctx);
        double dz = def.shapeDirection()[2].eval(ctx);
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > 0.0001) {
            dx /= len;
            dy /= len;
            dz /= len;
        } else {
            dy = 1.0;
        }
        double speed = def.initialSpeed().eval(ctx) * 0.05;
        BedrockParticle particle = new BedrockParticle(
                level,
                origin.x + ox, origin.y + oy, origin.z + oz,
                dx * speed, dy * speed, dz * speed,
                def
        );
        Minecraft.getInstance().particleEngine.add(particle);
    }
}
