package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.lair.Course;
import com.mervyn.beastwright.lair.Helm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction8;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

class TravelGoal extends Goal {

    private static final int HOP = 16;
    private static final int LEAP = 60;
    private static final int LEAP_STEP = 4;
    private static final double GETS_SOMEWHERE = 6.0;
    private static final float[] SWERVES = {0.0f, 30.0f, -30.0f, 60.0f, -60.0f};
    private static final int CLIMB = 16;
    private static final int HOVER = 5;
    private static final int LOOK_AGAIN = 10;
    private static final int STALLED_AFTER = 80;
    private static final double STALLED_UNDER = 3.0;
    private static final int LONGEST_REST = 120;

    private final LairKeeper keeper;
    private final double speed;
    private Vec3 home = Vec3.ZERO;
    private Vec3 last = Vec3.ZERO;
    private Course course = Course.STILL;
    private Direction8 heading = Direction8.NORTH;
    private int lookAgain;
    private int sinceMoved;

    TravelGoal(LairKeeper keeper, double speed) {
        this.keeper = keeper;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return keeper.course() != Course.STILL && !keeper.staying() && keeper.getTarget() == null;
    }

    @Override
    public void start() {
        look();
    }

    @Override
    public void stop() {
        keeper.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (course != keeper.course() || heading != keeper.heading()) {
            if (course != keeper.course()) {
                home = keeper.position();
            }
            course = keeper.course();
            heading = keeper.heading();
            look();
        }
        sinceMoved++;
        if (gained() >= STALLED_UNDER) {
            last = keeper.position();
            sinceMoved = 0;
        }
        if (--lookAgain > 0) {
            return;
        }
        lookAgain = LOOK_AGAIN;
        if (!landReady()) {
            sinceMoved = 0;
            return;
        }
        if (course == Course.WALK) {
            walk();
        } else if (keeper.getNavigation().isDone()) {
            wander();
        }
    }

    private void look() {
        keeper.getNavigation().stop();
        last = keeper.position();
        sinceMoved = 0;
        lookAgain = 0;
    }

    private double gained() {
        Vec3 moved = keeper.position().subtract(last);
        return course == Course.WALK ? moved.dot(towards(yaw(), 1.0)) : moved.horizontalDistance();
    }

    private float yaw() {
        return LairKeeper.yaw(heading);
    }

    private static Vec3 towards(float yaw, double distance) {
        return Vec3.directionFromRotation(0.0f, yaw).scale(distance);
    }

    // hasChunkAt is already true for a chunk that's still loading, and a boss that walks into one is gone until it's done
    private boolean landReady() {
        ServerLevel level = (ServerLevel) level();
        return ChunkPos.rangeClosed(keeper.chunkPosition(), Mth.positiveCeilDiv(HOP, 16)).allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()));
    }

    private void walk() {
        if (sinceMoved >= STALLED_AFTER) {
            if (leap()) {
                look();
            } else {
                keeper.setCourse(Course.STILL);
                Helm.stuck(keeper);
            }
            return;
        }
        if (!keeper.getNavigation().isDone()) {
            return;
        }
        for (float swerve : SWERVES) {
            if (head(yaw() + swerve, HOP)) {
                return;
            }
        }
    }

    private void wander() {
        Vec3 back = home.subtract(keeper.position());
        boolean strayed = back.horizontalDistance() > BWConfig.get().wanderDistance() - HOP;
        float yaw = strayed ? (float) Math.toDegrees(Math.atan2(-back.x, back.z)) : keeper.getRandom().nextFloat() * 360.0f;
        if (head(yaw, HOP) && !strayed) {
            lookAgain = keeper.getRandom().nextInt(LONGEST_REST);
        }
    }

    private boolean head(float yaw, double distance) {
        Vec3 way = towards(yaw, distance);
        Vec3 to = keeper.position().add(way);
        double y = keeper.isNoGravity() ? cruise(to.x, to.z) : ground(to.x, to.z);
        Path path = keeper.getNavigation().createPath(to.x, y, to.z, 1);
        if (path == null || path.getEndNode() == null) {
            return false;
        }
        Vec3 end = path.getEndNode().asVec3().subtract(keeper.position());
        return end.dot(way.normalize()) >= GETS_SOMEWHERE && keeper.getNavigation().moveTo(path, speed);
    }

    private boolean leap() {
        for (int distance = HOP / 2; distance <= LEAP; distance += LEAP_STEP) {
            for (float swerve : SWERVES) {
                Vec3 to = keeper.position().add(towards(yaw() + swerve, distance));
                Vec3 at = level().hasChunkAt(BlockPos.containing(to)) ? footing(to) : null;
                if (at != null) {
                    keeper.moveTo(at.x, at.y, at.z, yaw(), keeper.getXRot());
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    private Vec3 footing(Vec3 to) {
        if (keeper.isNoGravity()) {
            Vec3 at = new Vec3(to.x, cruise(to.x, to.z), to.z);
            return level().noBlockCollision(keeper, box(at)) ? at : null;
        }
        int y = ground(to.x, to.z);
        for (int dy = CLIMB; dy >= -CLIMB; dy--) {
            Vec3 at = Vec3.atBottomCenterOf(BlockPos.containing(to.x, y + dy, to.z));
            AABB box = box(at);
            if (level().noBlockCollision(keeper, box) && !level().containsAnyLiquid(box.expandTowards(0.0, -1.0, 0.0))
                    && !level().noBlockCollision(keeper, box.move(0.0, -0.1, 0.0))) {
                return at;
            }
        }
        return null;
    }

    private AABB box(Vec3 at) {
        return keeper.getDimensions(keeper.getPose()).makeBoundingBox(at);
    }

    private int ground(double x, double z) {
        BlockPos at = BlockPos.containing(x, keeper.getY(), z);
        return level().dimensionType().hasCeiling() ? at.getY() : level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
    }

    private double cruise(double x, double z) {
        BlockPos at = BlockPos.containing(x, keeper.getY(), z);
        boolean dive = keeper.isInWater() && level().getFluidState(at).is(FluidTags.WATER);
        if (dive || level().dimensionType().hasCeiling()) {
            return keeper.getY();
        }
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + HOVER;
    }

    private Level level() {
        return keeper.level();
    }
}
