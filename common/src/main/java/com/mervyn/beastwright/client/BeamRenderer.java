package com.mervyn.beastwright.client;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mervyn.beastwright.client.fx.BedrockParticleEngine;
import com.mervyn.beastwright.entity.Beam;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BeamRenderer<T extends Entity & GeoEntity & Beam, R extends EntityRenderState & GeoRenderState> extends AimedRenderer<T, R> {

    private static final DataTicket<Float> LENGTH = DataTicket.create("beastwright_length", Float.class);
    private static final DataTicket<Owner> OWNER = DataTicket.create("beastwright_owner", Owner.class);
    private static final int SHEATH_COLOUR = 0x66FFFFFF;

    private final float piece;
    private final String muzzle;

    private enum Part {
        LIGHT, SOLID, GLOW
    }

    private record Owner(int id, int tick, Vec3 toBeam) {
    }

    public BeamRenderer(EntityRendererProvider.Context context, String id, float piece, String muzzle) {
        super(context, id);
        this.piece = piece;
        this.muzzle = muzzle;
        withRenderLayer(new GlowmaskLayer<T, R>(this, glowmask(id)) {
            @Override
            protected void submitGlow(RenderPassInfo<R> pass, OrderedSubmitNodeCollector tasks, RenderType glowType) {
                submitPart(pass, tasks, glowType, Part.GLOW);
            }
        });
    }

    @Override
    protected AABB getBoundingBoxForCulling(T animatable) {
        return animatable.getBoundingBoxForCulling();
    }

    @Override
    protected float yaw(T animatable) {
        return animatable.beamYaw();
    }

    @Override
    protected float pitch(T animatable) {
        return animatable.beamPitch();
    }

    @Override
    public RenderType getRenderType(R state, Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R state, float partialTick) {
        super.addRenderData(animatable, relatedObject, state, partialTick);
        state.addGeckolibData(LENGTH, animatable.length());
        Entity owner = animatable.level().getEntity(animatable.ownerId());
        if (owner != null) {
            Vec3 toBeam = owner.getPosition(partialTick).subtract(owner.position()).subtract(animatable.getPosition(partialTick));
            state.addGeckolibData(OWNER, new Owner(owner.getId(), owner.tickCount, toBeam));
        }
    }

    @Override
    public void preRenderPass(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        R state = pass.renderState();
        Owner owner = state.getGeckolibData(OWNER);
        Vec3 mouth = owner == null ? null : BedrockParticleEngine.onScreen(owner.id(), owner.tick(), muzzle);
        if (mouth != null) {
            Vec3 out = mouth.add(owner.toBeam());
            Vec3 line = Vec3.directionFromRotation(state.getGeckolibData(PITCH), state.getGeckolibData(YAW)).scale(state.getGeckolibData(LENGTH)).subtract(out);
            pass.poseStack().translate(out.x, out.y, out.z);
            pass.poseStack().mulPose(Axis.YP.rotation((float) -Mth.atan2(-line.x, line.z)));
            pass.poseStack().mulPose(Axis.XP.rotation((float) Mth.atan2(-line.y, line.horizontalDistance())));
            state.addGeckolibData(LENGTH, (float) line.length());
        } else {
            super.preRenderPass(pass, tasks);
        }
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<R> pass, OrderedSubmitNodeCollector tasks, @Nullable RenderType renderType) {
        if (renderType == null) {
            return;
        }
        if (pass.model().isMissingno()) {
            super.submitRenderTasks(pass, tasks, renderType);
            return;
        }
        submitPart(pass, tasks, RenderTypes.entityCutout(getTextureLocation(pass.renderState())), Part.SOLID);
        submitPart(pass, tasks, renderType, Part.LIGHT);
    }

    private void submitPart(RenderPassInfo<R> pass, OrderedSubmitNodeCollector tasks, RenderType renderType, Part part) {
        float length = pass.getGeckolibData(LENGTH);
        int colour = part == Part.GLOW ? 0xFFFFFFFF : pass.renderColor();
        tasks.submitCustomGeometry(pass.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poses = new PoseStack();
            poses.last().set(pose);
            pass.renderPosed(() -> {
                for (GeoBone bone : pass.model().topLevelBones()) {
                    renderBone(poses, bone, buffer, part, false, length, piece, colour);
                }
            });
        });
    }

    private void renderBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, Part part, boolean inSolid, float length, float left, int colour) {
        String name = bone.name();
        boolean sheath = name.equals("beam_sheath");
        if (part == Part.GLOW && sheath) {
            return;
        }
        boolean solid = inSolid || name.startsWith("ring_") || name.startsWith("planet_") || name.startsWith("chip_");
        int boneColour = sheath ? SHEATH_COLOUR : colour;
        boolean beam = name.equals("beam");
        int pieces = beam ? Math.max(1, Mth.ceil(length / piece)) : 1;
        for (int i = 0; i < pieces; i++) {
            float pieceLeft = beam ? length - piece * i : left;
            poses.pushPose();
            if (beam) {
                poses.translate(0.0f, 0.0f, -piece * i);
            }
            RenderUtil.prepMatrixForBone(poses, bone);
            if (part == Part.GLOW || solid == (part == Part.SOLID)) {
                renderCubes(poses, bone, buffer, pieceLeft, solid && part == Part.SOLID ? LightCoordsUtil.pack(15, 0) : LightCoordsUtil.FULL_BRIGHT, boneColour);
            }
            if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
                for (GeoBone child : bone.children()) {
                    renderBone(poses, child, buffer, part, solid, length, pieceLeft, boneColour);
                }
            }
            poses.popPose();
        }
    }

    private void renderCubes(PoseStack poses, GeoBone bone, VertexConsumer buffer, float left, int light, int colour) {
        if (!(bone instanceof CuboidGeoBone cuboid) || bone.frameSnapshot != null && bone.frameSnapshot.isHidden()) {
            return;
        }
        float moved = bone.frameSnapshot == null ? 0.0f : bone.frameSnapshot.getTranslateZ();
        float end = left >= piece ? Float.NEGATIVE_INFINITY : -left - moved / 16.0f;
        for (GeoCube cube : cuboid.cubes) {
            float near = Float.NEGATIVE_INFINITY;
            float far = Float.POSITIVE_INFINITY;
            for (GeoQuad quad : cube.quads()) {
                if (quad != null) {
                    for (GeoVertex vertex : quad.vertices()) {
                        near = Math.max(near, vertex.posZ());
                        far = Math.min(far, vertex.posZ());
                    }
                }
            }
            boolean spansPiece = near - far > piece / 2;
            if (!spansPiece && (near + far) / 2 < end) {
                continue;
            }
            poses.pushPose();
            (spansPiece && left < piece ? shorten(cube, end) : cube).render(poses, buffer, light, OverlayTexture.NO_OVERLAY, colour);
            poses.popPose();
        }
    }

    private static GeoCube shorten(GeoCube cube, float end) {
        GeoQuad[] quads = new GeoQuad[cube.quads().length];
        for (int i = 0; i < quads.length; i++) {
            GeoQuad quad = cube.quads()[i];
            quads[i] = quad == null ? null : new GeoQuad(shorten(quad.vertices(), end), quad.normalX(), quad.normalY(), quad.normalZ(), quad.direction());
        }
        return new GeoCube(quads, cube.pivot(), cube.rotation(), cube.size());
    }

    private static GeoVertex[] shorten(GeoVertex[] corners, float end) {
        GeoVertex[] cut = corners.clone();
        for (int i = 0; i < corners.length; i++) {
            GeoVertex corner = corners[i];
            if (corner.posZ() >= end) {
                continue;
            }
            GeoVertex near = corners[(i + 1) % corners.length];
            if (near.posZ() <= corner.posZ()) {
                near = corners[(i + corners.length - 1) % corners.length];
            }
            float rise = near.posZ() - corner.posZ();
            float part = rise > 0.0f ? (end - corner.posZ()) / rise : 0.0f;
            cut[i] = new GeoVertex(corner.posX(), corner.posY(), end, Mth.lerp(part, corner.texU(), near.texU()), Mth.lerp(part, corner.texV(), near.texV()));
        }
        return cut;
    }
}
