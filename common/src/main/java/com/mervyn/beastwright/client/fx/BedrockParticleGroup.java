package com.mervyn.beastwright.client.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;

public class BedrockParticleGroup extends ParticleGroup<BedrockParticle> {

    private final QuadParticleRenderState state = new QuadParticleRenderState() {
        // Particles in one order are drawn in any order, and vanilla's would paint over the ones in front of them
        @Override
        public void submit(SubmitNodeCollector tasks, CameraRenderState camera) {
            if (!isEmpty()) {
                tasks.order(1).submitQuadParticleGroup(this);
            }
        }
    };

    public BedrockParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
        for (BedrockParticle particle : particles) {
            particle.extract(state, camera, partialTick);
        }
        return state;
    }
}
