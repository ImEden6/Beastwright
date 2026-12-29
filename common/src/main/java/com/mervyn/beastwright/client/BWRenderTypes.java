package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.mixin.RenderTypeInvoker;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;

public class BWRenderTypes {

    private static final DepthStencilState NO_DEPTH_WRITE = new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);

    // Vanilla's eyes stopped adding to what's behind them, and its fog would add the fog colour on top of an additive glow
    public static final RenderPipeline GLOW = RenderPipeline.builder()
            .withLocation(id("pipeline/glow"))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withVertexShader("core/entity")
            .withFragmentShader(id("core/glow"))
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
            .withDepthStencilState(NO_DEPTH_WRITE)
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .build();

    public static final RenderPipeline PARTICLE = RenderPipeline.builder()
            .withLocation(id("pipeline/particle"))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withVertexShader("core/particle")
            .withFragmentShader("core/particle")
            .withSampler("Sampler0")
            .withSampler("Sampler2")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(NO_DEPTH_WRITE)
            .withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
            .build();

    private static final Function<Identifier, RenderType> GLOWS = Util.memoize(texture ->
            RenderTypeInvoker.beastwright$create("beastwright_glow", RenderSetup.builder(GLOW).withTexture("Sampler0", texture).createRenderSetup()));

    static {
        assignIris(GLOW, "EMISSIVE_ENTITIES", "SHADOW_ENTITIES");
        assignIris(PARTICLE, "PARTICLES_TRANSLUCENT", "SHADOW");
    }

    public static RenderType glow(Identifier texture) {
        return GLOWS.apply(texture);
    }

    // Iris draws nothing sensible for a pipeline it doesn't know once a shader pack is on
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void assignIris(RenderPipeline pipeline, String program, String shadowProgram) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class programs = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Class shadowPrograms = Class.forName("net.irisshaders.iris.api.v0.IrisShadowProgram");
            Object iris = api.getMethod("getInstance").invoke(null);
            api.getMethod("assignPipeline", RenderPipeline.class, programs).invoke(iris, pipeline, Enum.valueOf(programs, program));
            api.getMethod("assignPipelineShadow", RenderPipeline.class, shadowPrograms).invoke(iris, pipeline, Enum.valueOf(shadowPrograms, shadowProgram));
        } catch (ClassNotFoundException e) {
            Constants.LOG.debug("No Iris, {} stays with its own shader", pipeline.getLocation());
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Couldn't hand {} to Iris", pipeline.getLocation(), e);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }
}
