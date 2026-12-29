package com.mervyn.beastwright.client.fx;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.BWRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Quaternionf;

import java.util.List;
import java.util.function.BiFunction;

public class BedrockParticle extends Particle implements MolangExpr.Context {

    public static final ParticleRenderType GROUP = new ParticleRenderType(Constants.MOD_ID + ":bedrock", "BW");

    // The particle renderer tells layers apart by identity, so one per particle would shuffle the draw order
    private static final BiFunction<Identifier, Boolean, SingleQuadParticle.Layer> LAYERS = Util.memoize((texture, blend) ->
            new SingleQuadParticle.Layer(blend, texture, blend ? BWRenderTypes.PARTICLE : RenderPipelines.OPAQUE_PARTICLE));

    private final BedrockParticleDef def;
    private final float random3;
    private final SingleQuadParticle.Layer layer;
    private final float spinRate;
    private float roll;
    private float oRoll;
    private float rCol;
    private float gCol;
    private float bCol;
    private float alpha;

    public BedrockParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, BedrockParticleDef def) {
        super(level, x, y, z, vx, vy, vz);
        this.def = def;
        // Loads the texture now. The renderer would do it in the middle of a render pass, and that crashes
        Minecraft.getInstance().getTextureManager().getTexture(def.texture());
        this.random3 = level.getRandom().nextFloat();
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
        this.layer = LAYERS.apply(def.texture(), !"particles_alpha".equals(def.material()));
        updateTint(0.0f);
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
            BedrockParticleDef.ColorStop s = stops.getFirst();
            tint(s.r(), s.g(), s.b(), s.a());
            return;
        }
        BedrockParticleDef.ColorStop prev = stops.getFirst();
        BedrockParticleDef.ColorStop next = stops.getLast();
        for (int i = 0; i < stops.size() - 1; i++) {
            if (t >= stops.get(i).t() && t <= stops.get(i + 1).t()) {
                prev = stops.get(i);
                next = stops.get(i + 1);
                break;
            }
        }
        float span = Math.max(0.0001f, next.t() - prev.t());
        float u = Mth.clamp((t - prev.t()) / span, 0.0f, 1.0f);
        tint(Mth.lerp(u, prev.r(), next.r()), Mth.lerp(u, prev.g(), next.g()), Mth.lerp(u, prev.b(), next.b()), Mth.lerp(u, prev.a(), next.a()));
    }

    private void tint(float r, float g, float b, float a) {
        rCol = r;
        gCol = g;
        bCol = b;
        alpha = a;
    }

    public void extract(QuadParticleRenderState state, Camera camera, float partialTicks) {
        float t = Math.min(1.0f, (this.age + partialTicks) / Math.max(1, this.lifetime));
        updateTint(t);

        float halfSize = Math.max(0.01f, def.size()[0].eval(this));

        double px = Mth.lerp(partialTicks, this.xo, this.x) - camera.position().x();
        double py = Mth.lerp(partialTicks, this.yo, this.y) - camera.position().y();
        double pz = Mth.lerp(partialTicks, this.zo, this.z) - camera.position().z();

        Quaternionf quat = new Quaternionf(camera.rotation());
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

        int light = def.lit() ? LightCoordsUtil.FULL_BRIGHT : getLightCoords(partialTicks);
        int colour = ARGB.colorFromFloat(alpha, rCol, gCol, bCol);

        state.add(layer, (float) px, (float) py, (float) pz, quat.x, quat.y, quat.z, quat.w, halfSize, u0, u1, v0, v1, colour, light);
        if (flat) {
            quat.rotateX(Mth.PI);
            state.add(layer, (float) px, (float) py, (float) pz, quat.x, quat.y, quat.z, quat.w, halfSize, u0, u1, v1, v0, colour, light);
        }
    }

    @Override
    public ParticleRenderType getGroup() {
        return GROUP;
    }

    @Override
    public float random(float min, float max) {
        return min >= max ? min : min + level.getRandom().nextFloat() * (max - min);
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
