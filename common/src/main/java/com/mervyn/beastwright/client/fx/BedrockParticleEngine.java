package com.mervyn.beastwright.client.fx;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.BastionTremor;
import com.mervyn.beastwright.entity.LighthouseBastion;
import com.mervyn.beastwright.entity.PneumaticAirLance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class BedrockParticleEngine {

    private static final Set<String> NOZZLES = Set.of(
            "breath_origin", "nostril_left", "nostril_right", "tail_thruster",
            "jaw_vent", "jaw_bite", "mouth_kiln", "mouth_blast", "maw_beam"
    );
    private static final Map<Integer, Map<String, Locator>> LOCATORS = new ConcurrentHashMap<>();
    private static final List<ActiveEmitter> EMITTERS = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();

    private record Locator(Vec3 pos, Quaternionf rotation, int seen) {
    }

    private record Burst(Entity entity, String locator, BedrockParticleDef def, Supplier<Vec3> aim, int asked) {
    }

    private static final class ActiveEmitter {
        final int entityId;
        final String locator;
        final BedrockParticleDef def;
        final Supplier<Vec3> aim;
        final int maxTicks;
        int ageTicks;
        float accumulator;

        ActiveEmitter(int entityId, String locator, BedrockParticleDef def, Supplier<Vec3> aim) {
            this.entityId = entityId;
            this.locator = locator;
            this.def = def;
            this.aim = aim;
            this.maxTicks = Math.max(1, Math.round(def.activeTime() * 20.0f));
        }
    }

    private BedrockParticleEngine() {
    }

    public static void updateLocators(Entity entity, BakedGeoModel model, String... names) {
        Map<String, Locator> map = LOCATORS.computeIfAbsent(entity.getId(), k -> new ConcurrentHashMap<>());
        for (String name : names) {
            model.getBone(name).ifPresent(bone -> {
                Quaternionf rotation = bone.getWorldSpaceMatrix().getUnnormalizedRotation(new Quaternionf());
                Vector3d pos = bone.getWorldPosition();
                map.put(name, new Locator(new Vec3(pos.x, pos.y, pos.z), rotation, entity.tickCount));
            });
        }
        BURSTS.removeIf(burst -> burst.entity() == entity && go(burst));
    }

    private static boolean go(Burst burst) {
        Entity entity = burst.entity();
        if (entity.level() instanceof ClientLevel level && level == Minecraft.getInstance().level) {
            Vec3 pos = resolvePos(entity, burst.locator());
            Quaternionf rotation = resolveRotation(entity, burst.locator(), burst.def(), burst.aim().get());
            for (int i = 0; i < burst.def().instantCount(); i++) {
                spawnOne(level, pos, rotation, burst.def());
            }
        }
        return true;
    }

    @Nullable
    public static Vec3 onScreen(@Nullable Entity entity, String name) {
        Locator locator = entity == null ? null : tracked(entity, name);
        return locator != null && entity.tickCount - locator.seen() <= 1 ? locator.pos() : null;
    }

    public static void clearEntity(int entityId) {
        LOCATORS.remove(entityId);
    }

    public static void onKeyframe(Entity entity, String effect, String locator, Supplier<Vec3> aim) {
        if (!(entity.level() instanceof ClientLevel level)) {
            return;
        }
        if (entity instanceof LighthouseBastion bastion) {
            boolean unrendered = bastion.unrendered();
            BastionTremor.feel(level, effect, unrendered ? bastion.soundSpot(locator) : resolvePos(entity, locator));
            if (unrendered) {
                return;
            }
        }
        ResourceLocation id = effect.contains(":")
                ? ResourceLocation.parse(effect)
                : ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, effect);
        BedrockParticleDef def = BedrockParticleLoader.INSTANCE.get(id);
        if (def == null) {
            return;
        }
        if (def.instantCount() > 0) {
            BURSTS.add(new Burst(entity, locator, def, aim, entity.tickCount));
        }
        if (def.steadyRate() > 0.0f) {
            EMITTERS.add(new ActiveEmitter(entity.getId(), locator, def, aim));
        }
    }

    public static void tick(ClientLevel level) {
        BURSTS.removeIf(burst -> (burst.entity().tickCount != burst.asked() || burst.entity().isRemoved()) && go(burst));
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
            Quaternionf rotation = resolveRotation(entity, e.locator, e.def, e.aim.get());
            for (int i = 0; i < toSpawn; i++) {
                spawnOne(level, pos, rotation, e.def);
            }
        }
    }

    private static Locator tracked(Entity entity, String name) {
        Map<String, Locator> map = LOCATORS.get(entity.getId());
        Locator locator = map == null ? null : map.get(name);
        return locator != null && locator.pos().lengthSqr() > 0.0001 ? locator : null;
    }

    private static Quaternionf resolveRotation(Entity entity, String name, BedrockParticleDef def, Vec3 aim) {
        Vector3f axis = def.axis();
        if (aim != null) {
            return new Quaternionf().rotationTo(axis, aim.toVector3f());
        }
        if (Math.abs(axis.x) < 0.0001f && Math.abs(axis.z) < 0.0001f) {
            return new Quaternionf();
        }
        Locator locator = NOZZLES.contains(name) ? tracked(entity, name) : null;
        if (locator != null) {
            return locator.rotation();
        }
        if (entity instanceof PneumaticAirLance lance) {
            return facing(lance.beamYaw(), lance.beamPitch());
        }
        return facing(entity instanceof LivingEntity living ? living.yBodyRot : entity.getYRot(), 0.0f);
    }

    static Quaternionf facing(float yaw, float pitch) {
        return new Quaternionf().rotationY((180.0f - yaw) * Mth.DEG_TO_RAD).rotateX(-pitch * Mth.DEG_TO_RAD);
    }

    private static Vec3 resolvePos(Entity entity, String name) {
        Locator locator = tracked(entity, name);
        if (locator != null) {
            return locator.pos();
        }
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static void spawnOne(ClientLevel level, Vec3 origin, Quaternionf rotation, BedrockParticleDef def) {
        RandomSource rng = level.random;
        Vector3d spawn = def.spawnPoint(rng);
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

        Vector3f dir = def.launchDirection(spawn, rotation, ctx);
        spawn.add(def.shapeOffset());
        double speed = def.initialSpeed().eval(ctx) * 0.05;
        BedrockParticle particle = new BedrockParticle(
                level,
                origin.x + spawn.x, origin.y + spawn.y, origin.z + spawn.z,
                dir.x * speed, dir.y * speed, dir.z * speed,
                def
        );
        Minecraft.getInstance().particleEngine.add(particle);
    }
}
