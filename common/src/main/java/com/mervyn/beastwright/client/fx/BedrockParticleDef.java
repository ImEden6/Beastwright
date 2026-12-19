package com.mervyn.beastwright.client.fx;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record BedrockParticleDef(
        ResourceLocation id,
        String material,
        ResourceLocation texture,
        MolangExpr maxLifetime,
        MolangExpr initialSpeed,
        MolangExpr[] acceleration,
        MolangExpr drag,
        MolangExpr[] size,
        String facingMode,
        int texWidth,
        int texHeight,
        int uvX,
        int uvY,
        int uvW,
        int uvH,
        boolean flipbook,
        int flipStepX,
        int flipStepY,
        int flipMaxFrame,
        boolean flipStretchToLifetime,
        float flipFps,
        List<ColorStop> colorStops,
        boolean lit,
        MolangExpr spinRotation,
        MolangExpr spinRate,
        boolean collision,
        float collisionRestitution,
        float collisionDrag,
        int instantCount,
        float steadyRate,
        int steadyMax,
        float activeTime,
        String shape,
        float shapeRadius,
        MolangExpr[] shapeDirection,
        int radial,
        boolean surfaceOnly,
        Vector3f shapeOffset,
        boolean localPosition,
        boolean localRotation
) {

    private static final MolangExpr.Context MIDPOINT = new MolangExpr.Context() {
        @Override
        public float random(float min, float max) {
            return (min + max) * 0.5f;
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

    public record ColorStop(float t, float r, float g, float b, float a) {
    }

    public static BedrockParticleDef parse(ResourceLocation id, JsonObject root) {
        JsonObject effect = root.getAsJsonObject("particle_effect");
        JsonObject desc = effect.getAsJsonObject("description");
        JsonObject renderParams = desc.getAsJsonObject("basic_render_parameters");
        String material = renderParams.has("material") ? renderParams.get("material").getAsString() : "particles_blend";
        String texRaw = renderParams.get("texture").getAsString();
        if (!texRaw.endsWith(".png")) {
            texRaw = texRaw + ".png";
        }
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), texRaw);

        JsonObject comps = effect.getAsJsonObject("components");

        MolangExpr maxLifetime = MolangExpr.constant(1.0f);
        if (comps.has("minecraft:particle_lifetime_expression")) {
            JsonObject c = comps.getAsJsonObject("minecraft:particle_lifetime_expression");
            if (c.has("max_lifetime")) {
                maxLifetime = expr(c.get("max_lifetime"));
            }
        }

        MolangExpr initialSpeed = MolangExpr.constant(0.0f);
        if (comps.has("minecraft:particle_initial_speed")) {
            initialSpeed = expr(comps.get("minecraft:particle_initial_speed"));
        }

        MolangExpr[] accel = {MolangExpr.constant(0), MolangExpr.constant(0), MolangExpr.constant(0)};
        MolangExpr drag = MolangExpr.constant(0);
        if (comps.has("minecraft:particle_motion_dynamic")) {
            JsonObject c = comps.getAsJsonObject("minecraft:particle_motion_dynamic");
            if (c.has("linear_acceleration")) {
                accel = exprVec3(c.getAsJsonArray("linear_acceleration"));
            }
            if (c.has("linear_drag_coefficient")) {
                drag = expr(c.get("linear_drag_coefficient"));
            }
        }

        MolangExpr[] size = {MolangExpr.constant(0.2f), MolangExpr.constant(0.2f)};
        String facingMode = "lookat_xyz";
        int texW = 16, texH = 16, uvX = 0, uvY = 0, uvW = 16, uvH = 16;
        boolean flipbook = false, flipStretch = false;
        int flipStepX = 0, flipStepY = 0, flipMaxFrame = 1;
        float flipFps = 10.0f;
        if (comps.has("minecraft:particle_appearance_billboard")) {
            JsonObject c = comps.getAsJsonObject("minecraft:particle_appearance_billboard");
            if (c.has("size")) {
                JsonArray a = c.getAsJsonArray("size");
                size = new MolangExpr[]{expr(a.get(0)), expr(a.get(1))};
            }
            if (c.has("facing_camera_mode")) {
                facingMode = c.get("facing_camera_mode").getAsString();
            }
            if (c.has("uv")) {
                JsonObject u = c.getAsJsonObject("uv");
                texW = u.has("texture_width") ? u.get("texture_width").getAsInt() : 16;
                texH = u.has("texture_height") ? u.get("texture_height").getAsInt() : 16;
                if (u.has("flipbook")) {
                    flipbook = true;
                    JsonObject f = u.getAsJsonObject("flipbook");
                    JsonArray base = f.getAsJsonArray("base_UV");
                    JsonArray sz = f.getAsJsonArray("size_UV");
                    JsonArray step = f.getAsJsonArray("step_UV");
                    uvX = base.get(0).getAsInt();
                    uvY = base.get(1).getAsInt();
                    uvW = sz.get(0).getAsInt();
                    uvH = sz.get(1).getAsInt();
                    flipStepX = step.get(0).getAsInt();
                    flipStepY = step.get(1).getAsInt();
                    flipMaxFrame = f.has("max_frame") ? f.get("max_frame").getAsInt() : 1;
                    flipStretch = f.has("stretch_to_lifetime") && f.get("stretch_to_lifetime").getAsBoolean();
                    flipFps = f.has("frames_per_second") ? f.get("frames_per_second").getAsFloat() : 10.0f;
                } else {
                    if (u.has("uv")) {
                        JsonArray b = u.getAsJsonArray("uv");
                        uvX = b.get(0).getAsInt();
                        uvY = b.get(1).getAsInt();
                    }
                    if (u.has("uv_size")) {
                        JsonArray sz = u.getAsJsonArray("uv_size");
                        uvW = sz.get(0).getAsInt();
                        uvH = sz.get(1).getAsInt();
                    } else {
                        uvW = texW;
                        uvH = texH;
                    }
                }
            }
        }

        List<ColorStop> stops = new ArrayList<>();
        if (comps.has("minecraft:particle_appearance_tinting")) {
            JsonObject c = comps.getAsJsonObject("minecraft:particle_appearance_tinting");
            if (c.has("color") && c.get("color").isJsonObject()) {
                JsonObject color = c.getAsJsonObject("color");
                if (color.has("gradient") && color.get("gradient").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : color.getAsJsonObject("gradient").entrySet()) {
                        float t = Float.parseFloat(e.getKey());
                        JsonArray arr = e.getValue().getAsJsonArray();
                        stops.add(new ColorStop(
                                t,
                                arr.get(0).getAsFloat(),
                                arr.get(1).getAsFloat(),
                                arr.get(2).getAsFloat(),
                                arr.size() > 3 ? arr.get(3).getAsFloat() : 1.0f
                        ));
                    }
                    stops.sort((a, b) -> Float.compare(a.t(), b.t()));
                }
            }
        }
        if (stops.isEmpty()) {
            stops.add(new ColorStop(0.0f, 1.0f, 1.0f, 1.0f, 1.0f));
        }

        boolean lit = comps.has("minecraft:particle_appearance_lighting");

        MolangExpr spinRot = MolangExpr.constant(0);
        MolangExpr spinRate = MolangExpr.constant(0);
        if (comps.has("minecraft:particle_initial_spin")) {
            JsonObject c = comps.getAsJsonObject("minecraft:particle_initial_spin");
            if (c.has("rotation")) {
                spinRot = expr(c.get("rotation"));
            }
            if (c.has("rotation_rate")) {
                spinRate = expr(c.get("rotation_rate"));
            }
        }

        boolean collision = false;
        float restitution = 0.0f, colDrag = 0.0f;
        if (comps.has("minecraft:particle_motion_collision")) {
            collision = true;
            JsonObject c = comps.getAsJsonObject("minecraft:particle_motion_collision");
            restitution = c.has("coefficient_of_restitution") ? c.get("coefficient_of_restitution").getAsFloat() : 0.0f;
            colDrag = c.has("collision_drag") ? c.get("collision_drag").getAsFloat() : 0.0f;
        }

        int instantCount = 0;
        if (comps.has("minecraft:emitter_rate_instant")) {
            JsonObject c = comps.getAsJsonObject("minecraft:emitter_rate_instant");
            instantCount = c.has("num_particles") ? c.get("num_particles").getAsInt() : 1;
        }

        float steadyRate = 0.0f;
        int steadyMax = 0;
        if (comps.has("minecraft:emitter_rate_steady")) {
            JsonObject c = comps.getAsJsonObject("minecraft:emitter_rate_steady");
            steadyRate = c.has("spawn_rate") ? c.get("spawn_rate").getAsFloat() : 10.0f;
            steadyMax = c.has("max_particles") ? c.get("max_particles").getAsInt() : 50;
        }

        float activeTime = 0.1f;
        if (comps.has("minecraft:emitter_lifetime_once")) {
            JsonObject c = comps.getAsJsonObject("minecraft:emitter_lifetime_once");
            activeTime = c.has("active_time") ? c.get("active_time").getAsFloat() : 0.1f;
        }

        String shape = "point";
        float shapeRadius = 0.0f;
        MolangExpr[] shapeDir = {MolangExpr.constant(0), MolangExpr.constant(1), MolangExpr.constant(0)};
        int radial = 0;
        boolean surfaceOnly = false;
        Vector3f shapeOffset = new Vector3f();
        if (comps.has("minecraft:emitter_shape_sphere")) {
            shape = "sphere";
        } else if (comps.has("minecraft:emitter_shape_disc")) {
            shape = "disc";
        }
        if (!"point".equals(shape)) {
            JsonObject c = comps.getAsJsonObject("minecraft:emitter_shape_" + shape);
            shapeRadius = c.has("radius") ? c.get("radius").getAsFloat() : 0.0f;
            surfaceOnly = c.has("surface_only") && c.get("surface_only").getAsBoolean();
            if (c.has("direction") && c.get("direction").isJsonArray()) {
                shapeDir = exprVec3(c.getAsJsonArray("direction"));
            } else if (c.has("direction")) {
                radial = switch (c.get("direction").getAsString()) {
                    case "outwards" -> 1;
                    case "inwards" -> -1;
                    default -> throw new IllegalArgumentException("Unknown direction: " + c.get("direction"));
                };
                if (c.has("offset")) {
                    JsonArray o = c.getAsJsonArray("offset");
                    shapeOffset.set(o.get(0).getAsFloat(), o.get(1).getAsFloat(), o.get(2).getAsFloat());
                }
            }
        }

        boolean localPos = false, localRot = false;
        if (comps.has("minecraft:emitter_local_space")) {
            JsonObject c = comps.getAsJsonObject("minecraft:emitter_local_space");
            localPos = c.has("position") && c.get("position").getAsBoolean();
            localRot = c.has("rotation") && c.get("rotation").getAsBoolean();
        }

        return new BedrockParticleDef(
                id, material, texture, maxLifetime, initialSpeed, accel, drag,
                size, facingMode, texW, texH, uvX, uvY, uvW, uvH,
                flipbook, flipStepX, flipStepY, flipMaxFrame, flipStretch, flipFps,
                stops, lit, spinRot, spinRate, collision, restitution, colDrag,
                instantCount, steadyRate, steadyMax, activeTime,
                shape, shapeRadius, shapeDir, radial, surfaceOnly, shapeOffset, localPos, localRot
        );
    }

    public Vector3d spawnPoint(RandomSource rng) {
        double theta = rng.nextDouble() * Math.PI * 2.0;
        if ("sphere".equals(shape)) {
            double r = surfaceOnly ? shapeRadius : rng.nextDouble() * shapeRadius;
            double phi = Math.acos(2.0 * rng.nextDouble() - 1.0);
            return new Vector3d(r * Math.sin(phi) * Math.cos(theta), r * Math.cos(phi), r * Math.sin(phi) * Math.sin(theta));
        }
        double r = surfaceOnly ? shapeRadius : Math.sqrt(rng.nextDouble()) * shapeRadius;
        return new Vector3d(r * Math.cos(theta), 0, r * Math.sin(theta));
    }

    public Vector3f launchDirection(Vector3d spawn, Quaternionf rotation, MolangExpr.Context ctx) {
        if (radial == 0) {
            return direction(ctx).rotate(rotation);
        }
        Vector3f dir = new Vector3f().set(spawn).mul(radial);
        if (dir.length() < 0.0001f) {
            dir.set(ctx.random(-1, 1), ctx.random(-1, 1), ctx.random(-1, 1));
        }
        return dir.normalize();
    }

    public Vector3f direction(MolangExpr.Context ctx) {
        Vector3f dir = new Vector3f(-shapeDirection[0].eval(ctx), shapeDirection[1].eval(ctx), shapeDirection[2].eval(ctx));
        return dir.length() > 0.0001f ? dir.normalize() : dir.set(0, 1, 0);
    }

    public Vector3f axis() {
        return direction(MIDPOINT);
    }

    private static MolangExpr expr(JsonElement el) {
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
            return MolangExpr.constant(el.getAsFloat());
        }
        return MolangExpr.parse(el.getAsString());
    }

    private static MolangExpr[] exprVec3(JsonArray arr) {
        return new MolangExpr[]{expr(arr.get(0)), expr(arr.get(1)), expr(arr.get(2))};
    }
}
