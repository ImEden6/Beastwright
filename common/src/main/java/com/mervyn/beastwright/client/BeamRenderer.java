package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.Beam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BeamRenderer<T extends Entity & GeoEntity & Beam> extends GeoEntityRenderer<T> {

    private static final float SHEATH_ALPHA = 0.4f;
    private final float piece;
    private final String muzzle;
    private float length;
    private float left;

    public BeamRenderer(EntityRendererProvider.Context context, String id, float piece, String muzzle) {
        super(context, new DefaultedEntityGeoModel<>(new ResourceLocation(Constants.MOD_ID, id)));
        this.piece = piece;
        this.muzzle = muzzle;
        left = piece;
        addRenderLayer(new GlowmaskLayer<>(this, new ResourceLocation(Constants.MOD_ID, "textures/entity/" + id + "_glowmask.png")));
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void preRender(
            PoseStack poseStack,
            T animatable,
            BakedGeoModel model,
            @Nullable MultiBufferSource bufferSource,
            @Nullable VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        if (!isReRender) {
            float yaw = animatable.beamYaw();
            float pitch = animatable.beamPitch();
            length = animatable.length();
            Entity owner = animatable.level().getEntity(animatable.ownerId());
            Vec3 mouth = BedrockParticleEngine.onScreen(owner, muzzle);
            if (mouth != null) {
                Vec3 out = mouth.subtract(owner.position()).add(owner.getPosition(partialTick)).subtract(animatable.getPosition(partialTick));
                Vec3 line = Vec3.directionFromRotation(pitch, yaw).scale(length).subtract(out);
                poseStack.translate(out.x, out.y, out.z);
                yaw = (float) (Mth.atan2(-line.x, line.z) * Mth.RAD_TO_DEG);
                pitch = (float) (Mth.atan2(-line.y, line.horizontalDistance()) * Mth.RAD_TO_DEG);
                length = (float) line.length();
            }
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        }
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            T animatable,
            GeoBone bone,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        String name = bone.getName();
        boolean sheath = name.equals("beam_sheath");
        if (isReRender && sheath) {
            return;
        }
        if (!isReRender && (name.startsWith("ring_") || name.startsWith("planet_") || name.startsWith("chip_"))) {
            renderType = RenderType.entityCutoutNoCull(getTextureLocation(animatable));
            packedLight = LightTexture.pack(15, 0);
        }
        float boneAlpha = sheath ? SHEATH_ALPHA : alpha;
        boolean beam = name.equals("beam");
        int pieces = beam ? Math.max(1, Mth.ceil(length / piece)) : 1;
        for (int i = 0; i < pieces; i++) {
            poseStack.pushPose();
            if (beam) {
                poseStack.translate(0.0f, 0.0f, -piece * i);
                left = length - piece * i;
            }
            super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, isReRender ? buffer : bufferSource.getBuffer(renderType), isReRender, partialTick, packedLight, packedOverlay, red, green, blue, boneAlpha);
            poseStack.popPose();
        }
        if (beam) {
            left = piece;
        }
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        if (left >= piece || bone.isHidden()) {
            super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            return;
        }
        float end = -left - bone.getPosZ() / 16.0f;
        for (GeoCube cube : bone.getCubes()) {
            float near = Float.NEGATIVE_INFINITY;
            float far = Float.POSITIVE_INFINITY;
            for (GeoQuad quad : cube.quads()) {
                if (quad != null) {
                    for (GeoVertex vertex : quad.vertices()) {
                        near = Math.max(near, vertex.position().z);
                        far = Math.min(far, vertex.position().z);
                    }
                }
            }
            boolean spansPiece = near - far > piece / 2;
            if (!spansPiece && (near + far) / 2 < end) {
                continue;
            }
            poseStack.pushPose();
            renderCube(poseStack, spansPiece ? shorten(cube, end) : cube, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            poseStack.popPose();
        }
    }

    private static GeoCube shorten(GeoCube cube, float end) {
        GeoQuad[] quads = new GeoQuad[cube.quads().length];
        for (int i = 0; i < quads.length; i++) {
            GeoQuad quad = cube.quads()[i];
            quads[i] = quad == null ? null : new GeoQuad(shorten(quad.vertices(), end), quad.normal(), quad.direction());
        }
        return new GeoCube(quads, cube.pivot(), cube.rotation(), cube.size(), cube.inflate(), cube.mirror());
    }

    private static GeoVertex[] shorten(GeoVertex[] corners, float end) {
        GeoVertex[] cut = corners.clone();
        for (int i = 0; i < corners.length; i++) {
            GeoVertex corner = corners[i];
            Vector3f at = corner.position();
            if (at.z >= end) {
                continue;
            }
            GeoVertex near = corners[(i + 1) % corners.length];
            if (near.position().z <= at.z) {
                near = corners[(i + corners.length - 1) % corners.length];
            }
            float rise = near.position().z - at.z;
            float part = rise > 0.0f ? (end - at.z) / rise : 0.0f;
            cut[i] = new GeoVertex(new Vector3f(at.x, at.y, end), Mth.lerp(part, corner.texU(), near.texU()), Mth.lerp(part, corner.texV(), near.texV()));
        }
        return cut;
    }
}
