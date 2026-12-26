package com.mervyn.beastwright.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BedrockParticle extends Particle implements MolangExpr.Context {

    private static final Map<String, ParticleRenderType> RENDER_TYPES = new ConcurrentHashMap<>();

    private final BedrockParticleDef def;
    private final float random3;
    private final ParticleRenderType renderType;
    private final float spinRate;

    public BedrockParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, BedrockParticleDef def) {
        super(level, x, y, z, vx, vy, vz);
        this.def = def;
        this.random3 = level.random.nextFloat();
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        float lifeSec = Math.max(0.05f, def.maxLifetime().eval(this));
        this.lifetime = Math.max(1, Math.round(lifeSec * 20.0f));
        this.roll = def.spinRotation().eval(this) * Mth.DEG_TO_RAD;
        this.oRoll = this.roll;
        this.spinRate = def.spinRate().eval(this) * Mth.DEG_TO_RAD / 20.0f;
        this.hasPhysics = def.collision();
        this.gravity = 0.0f;
        this.renderType = renderTypeFor(def.texture(), def.material());
        updateTint(0.0f);
    }

    private static ParticleRenderType renderTypeFor(ResourceLocation texture, String material) {
        boolean blend = !"particles_alpha".equals(material);
        String key = (blend ? "blend:" : "alpha:") + texture;
        return RENDER_TYPES.computeIfAbsent(key, k -> new ParticleRenderType() {
            @Override
            public void begin(BufferBuilder builder, TextureManager textureManager) {
                RenderSystem.depthMask(!blend);
                RenderSystem.setShaderTexture(0, texture);
                RenderSystem.enableBlend();
                if (blend) {
                    RenderSystem.defaultBlendFunc();
                } else {
                    RenderSystem.disableBlend();
                }
                builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
            }

            @Override
            public void end(Tesselator tesselator) {
                tesselator.end();
            }

            @Override
            public String toString() {
                return key;
            }
        });
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float drag = def.drag().eval(this);
        float dt = 0.05f;
        float ax = def.acceleration()[0].eval(this) * dt;
        float ay = def.acceleration()[1].eval(this) * dt;
        float az = def.acceleration()[2].eval(this) * dt;
        double damp = Math.max(0.0, 1.0 - drag * dt);
        this.xd = this.xd * damp + ax * dt;
        this.yd = this.yd * damp + ay * dt;
        this.zd = this.zd * damp + az * dt;
        boolean wasOnGround = this.onGround;
        this.move(this.xd, this.yd, this.zd);
        if (this.hasPhysics && !wasOnGround && this.onGround) {
            this.xd *= Math.max(0.0, 1.0 - def.collisionDrag());
            this.zd *= Math.max(0.0, 1.0 - def.collisionDrag());
            this.yd = -this.yd * def.collisionRestitution();
        }
        this.roll += this.spinRate;
        updateTint((float) this.age / (float) this.lifetime);
    }

    private void updateTint(float t) {
        List<BedrockParticleDef.ColorStop> stops = def.colorStops();
        if (stops.size() == 1) {
            BedrockParticleDef.ColorStop s = stops.get(0);
            setColor(s.r(), s.g(), s.b());
            setAlpha(s.a());
            return;
        }
        BedrockParticleDef.ColorStop prev = stops.get(0);
        BedrockParticleDef.ColorStop next = stops.get(stops.size() - 1);
        for (int i = 0; i < stops.size() - 1; i++) {
            if (t >= stops.get(i).t() && t <= stops.get(i + 1).t()) {
                prev = stops.get(i);
                next = stops.get(i + 1);
                break;
            }
        }
        float span = Math.max(0.0001f, next.t() - prev.t());
        float u = Mth.clamp((t - prev.t()) / span, 0.0f, 1.0f);
        setColor(Mth.lerp(u, prev.r(), next.r()), Mth.lerp(u, prev.g(), next.g()), Mth.lerp(u, prev.b(), next.b()));
        setAlpha(Mth.lerp(u, prev.a(), next.a()));
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float t = Math.min(1.0f, (this.age + partialTicks) / Math.max(1, this.lifetime));
        updateTint(t);

        float halfW = Math.max(0.01f, def.size()[0].eval(this));
        float halfH = Math.max(0.01f, def.size()[1].eval(this));

        double px = Mth.lerp(partialTicks, this.xo, this.x) - camera.getPosition().x();
        double py = Mth.lerp(partialTicks, this.yo, this.y) - camera.getPosition().y();
        double pz = Mth.lerp(partialTicks, this.zo, this.z) - camera.getPosition().z();

        Quaternionf quat = new Quaternionf(camera.rotation()).rotateY(Mth.PI);
        boolean flat = "emitter_transform_xz".equals(def.facingMode());
        if (flat) {
            quat.rotationX(Mth.HALF_PI);
        } else if ("emitter_transform_xy".equals(def.facingMode())) {
            quat.identity();
        }
        float r = Mth.lerp(partialTicks, this.oRoll, this.roll);
        if (r != 0.0f) {
            quat.rotateZ(r);
        }

        int frame = 0;
        if (def.flipbook() && def.flipMaxFrame() > 1) {
            if (def.flipStretchToLifetime()) {
                frame = Math.min(def.flipMaxFrame() - 1, (int) (t * def.flipMaxFrame()));
            } else {
                frame = Math.min(def.flipMaxFrame() - 1, (int) (age() * def.flipFps()));
            }
        }
        float u0 = (def.uvX() + frame * def.flipStepX()) / (float) def.texWidth();
        float v0 = (def.uvY() + frame * def.flipStepY()) / (float) def.texHeight();
        float u1 = (def.uvX() + frame * def.flipStepX() + def.uvW()) / (float) def.texWidth();
        float v1 = (def.uvY() + frame * def.flipStepY() + def.uvH()) / (float) def.texHeight();

        int light = def.lit() ? LightTexture.FULL_BRIGHT : getLightColor(partialTicks);

        Vector3f[] corners = {
                new Vector3f(halfW, -halfH, 0),
                new Vector3f(halfW, halfH, 0),
                new Vector3f(-halfW, halfH, 0),
                new Vector3f(-halfW, -halfH, 0)
        };
        for (Vector3f v : corners) {
            v.rotate(quat).add((float) px, (float) py, (float) pz);
        }

        float[] us = {u1, u1, u0, u0};
        float[] vs = {v1, v0, v0, v1};
        for (int i = 0; i < 4; i++) {
            buffer.vertex(corners[i].x(), corners[i].y(), corners[i].z()).uv(us[i], vs[i]).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
        }
        if (flat) {
            for (int i = 3; i >= 0; i--) {
                buffer.vertex(corners[i].x(), corners[i].y(), corners[i].z()).uv(us[i], vs[i]).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
            }
        }
    }

    // Overrides a method only Forge has, its culling box is smaller than the picture
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return renderType;
    }

    @Override
    public float random(float min, float max) {
        return min >= max ? min : min + level.random.nextFloat() * (max - min);
    }

    @Override
    public float age() {
        return this.age / 20.0f;
    }

    @Override
    public float lifetime() {
        return Math.max(0.05f, this.lifetime / 20.0f);
    }

    @Override
    public float random3() {
        return random3;
    }
}
