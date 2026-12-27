package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.lair.Course;
import com.mervyn.beastwright.lair.Helm;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.lair.TamedBosses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction8;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.TickTask;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToIntFunction;

public abstract class LairKeeper extends LairBoss implements OwnableEntity {

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(LairKeeper.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_STAYING = SynchedEntityData.defineId(LairKeeper.class, EntityDataSerializers.BOOLEAN);

    private static final float INGOT_HEAL = 25.0f;
    private static final double FOLLOW_START = 12.0;
    private static final double FOLLOW_STOP = 7.0;
    private static final double TELEPORT_AT = 40.0;
    private static final double GUARD_RANGE = 16.0;
    private static final double SINK_FROM = 8.0;
    // Positions reach clients in steps of 1/4096, so a flyer sinks by a whole number of them
    private static final double SINK_SPEED = 0.09375;

    private static final double PLAYER_SIT = -0.6;
    private static final int CREW_GONE = 60;
    private static final int LOOKOUT_EFFECTS = 200;
    private static final int STEER_EVERY = 8;

    private int generation;
    private Course course = Course.STILL;
    @Nullable
    private Direction8 heading;
    private int crewAt;
    private int steerCooldown;

    protected LairKeeper(EntityType<? extends LairKeeper> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_OWNER, Optional.empty());
        entityData.define(DATA_STAYING, false);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return entityData.get(DATA_OWNER).orElse(null);
    }

    @Override
    public boolean tamed() {
        return getOwnerUUID() != null || super.tamed();
    }

    @Override
    protected boolean showsBar() {
        return !tamed();
    }

    public boolean staying() {
        return entityData.get(DATA_STAYING);
    }

    public void setStaying(boolean staying) {
        entityData.set(DATA_STAYING, staying);
        if (staying) {
            calmDown();
            setDeltaMovement(Vec3.ZERO);
            if (door() != null) {
                setYRot(yBodyRot);
                setPos(Math.round(getX() * 4096.0) / 4096.0, Math.ceil(getY() * 4096.0) / 4096.0, Math.round(getZ() * 4096.0) / 4096.0);
            }
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (data.equals(DATA_STAYING) || data.equals(DATA_OWNER)) {
            refreshDimensions();
        }
    }

    protected void letIn(ServerPlayer visitor) {
        Interiors.enter(visitor, this);
    }

    @Nullable
    protected BossPart.Shape door() {
        return null;
    }

    public boolean settled() {
        return door() != null && staying() && getOwnerUUID() != null;
    }

    public Course course() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
        heading = heading();
        crewed();
        if (course != Course.STILL && staying()) {
            setStaying(false);
        }
    }

    public Direction8 heading() {
        return heading == null ? Direction8.values()[Math.floorMod(Math.round((yBodyRot - 180.0f) / 45.0f), 8)] : heading;
    }

    public void setHeading(Direction8 heading) {
        this.heading = heading;
    }

    public static float yaw(Direction8 heading) {
        return 180.0f + heading.ordinal() * 45.0f;
    }

    public void crewed() {
        crewAt = tickCount;
    }

    public Vec3 lookout() {
        return new Vec3(0.0, getBbHeight(), 0.0);
    }

    private void tickCrew() {
        if (course != Course.STILL && !isVehicle() && tickCount - crewAt > CREW_GONE) {
            setCourse(Course.STILL);
        }
        if (steerCooldown > 0) {
            steerCooldown--;
        }
        if (this instanceof LairMount || !(getFirstPassenger() instanceof ServerPlayer lookout)) {
            return;
        }
        Helm.keepAwake((ServerLevel) level(), getUUID(), blockPosition(), tickCount % Helm.REFRESH == 0);
        if (tickCount % 20 == 0) {
            lookout.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LOOKOUT_EFFECTS, 0, false, false, false));
            lookout.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, LOOKOUT_EFFECTS, 0, false, false, false));
        }
        if (steerCooldown == 0 && (lookout.xxa != 0.0f || lookout.zza != 0.0f)) {
            steerCooldown = STEER_EVERY;
            Course next = lookout.zza > 0.0f ? Course.WALK : lookout.zza < 0.0f ? Course.STILL : course;
            Helm.steer(lookout, this, next, -(int) Math.signum(lookout.xxa));
        }
    }

    protected Vec3 perch() {
        return lookout().yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (hasPassenger(passenger)) {
            Vec3 at = position().add(perch());
            double sit = passenger instanceof Player ? PLAYER_SIT : passenger.getMyRidingOffset();
            callback.accept(passenger, at.x, at.y + sit, at.z);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!(this instanceof LairMount) && passenger instanceof ServerPlayer lookout) {
            lookout.server.tell(new TickTask(lookout.server.getTickCount(), () -> Interiors.climbDown(lookout, this)));
        }
    }

    // A vehicle with one player on it leaves the world when they log off
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return this instanceof LairMount && super.hasExactlyOnePlayerPassenger();
    }

    public double exitDistance() {
        return 5.0;
    }

    public float doorYaw() {
        BossPart.Shape door = door();
        return door == null ? yBodyRot : yBodyRot - (float) Mth.atan2(door.x(), door.z()) * Mth.RAD_TO_DEG;
    }

    protected boolean atDoor(Player player) {
        BossPart.Shape door = door();
        Vec3 eye = player.getEyePosition();
        Vec3 out = Vec3.directionFromRotation(0.0f, doorYaw());
        if (door == null || out.dot(eye.subtract(position())) <= Math.hypot(door.x(), door.z()) - door.width() / 2.0) {
            return false;
        }
        Vec3 at = position().add(new Vec3(door.x(), door.y(), door.z()).yRot(-yBodyRot * Mth.DEG_TO_RAD));
        AABB box = EntityDimensions.scalable(door.width(), door.height()).makeBoundingBox(at);
        if (box.contains(eye)) {
            return out.dot(player.getLookAngle()) < 0.0;
        }
        return box.clip(eye, eye.add(player.getLookAngle().scale(8.0))).isPresent();
    }

    @Override
    public boolean canBeCollidedWith() {
        return settled();
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !(entity instanceof BossPart part && part.boss() == this) && super.canCollideWith(entity);
    }

    @Override
    public boolean isPushable() {
        return !settled() && super.isPushable();
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return settled() ? PushReaction.IGNORE : super.getPistonPushReaction();
    }

    @Override
    public void travel(Vec3 input) {
        if (settled()) {
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        }
        super.travel(input);
    }

    protected void sink() {
        move(MoverType.SELF, new Vec3(0.0, floorBelow() ? -SINK_SPEED : 0.0, 0.0));
        setDeltaMovement(Vec3.ZERO);
    }

    private boolean floorBelow() {
        AABB box = getBoundingBox();
        for (int y = Mth.ceil(box.minY) - 1; y + 1 >= box.minY - SINK_FROM; y--) {
            AABB layer = box.setMinY(y).setMaxY(Math.min(y + 1, box.minY)).deflate(1.0E-6);
            if (level().getBlockStates(layer).anyMatch(state -> state.getFluidState().is(FluidTags.LAVA))) {
                return false;
            }
            if (!clearOfBlocks(layer)) {
                return true;
            }
        }
        return false;
    }

    boolean clearOfBlocks(AABB box) {
        return !level().getBlockCollisions(this, box).iterator().hasNext();
    }

    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        if (settled()) {
            // Clients get the yaw as a byte. A finer one here puts the solid legs somewhere else than the player sees them
            setYRot(Mth.floor(getYRot() * 256.0f / 360.0f) * 360.0f / 256.0f);
            yBodyRot = getYRot();
            return animStep;
        }
        return super.tickHeadTurn(yRot, animStep);
    }

    public int generation() {
        return generation;
    }

    public void setGeneration(int generation) {
        this.generation = generation;
    }

    public void tame(Player player) {
        entityData.set(DATA_OWNER, Optional.of(player.getUUID()));
        addTag(BindingItem.TAMED);
        setPersistenceRequired();
        clearRestriction();
        calmDown();
    }

    protected void calmDown() {
        targetSelector.getAvailableGoals().forEach(WrappedGoal::stop);
        setTarget(null);
        getNavigation().stop();
    }

    @Override
    public boolean strikes(LivingEntity e) {
        if (!super.strikes(e)) {
            return false;
        }
        if (!tamed()) {
            return true;
        }
        if (sided(e)) {
            return false;
        }
        return e == getTarget() || e instanceof Enemy && !(e instanceof LairKeeper keeper && keeper.tamed());
    }

    private boolean sided(LivingEntity e) {
        UUID owner = getOwnerUUID();
        if (e instanceof LairKeeper keeper && keeper.tamed() && Objects.equals(owner, keeper.getOwnerUUID())) {
            return true;
        }
        return owner != null && (owner.equals(e.getUUID()) || e instanceof OwnableEntity pet && owner.equals(pet.getOwnerUUID()));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (tamed()) {
            if (staying() || target == this || sided(target)) {
                return false;
            }
            if (target instanceof Player player && getOwner() instanceof Player owner && !owner.canHarmPlayer(player)) {
                return false;
            }
        }
        return super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && tamed() && !canAttack(target)) {
            return;
        }
        super.setTarget(target);
    }

    protected void registerTargets() {
        targetSelector.addGoal(1, new OwnerFightGoal(LivingEntity::getLastHurtByMob, LivingEntity::getLastHurtByMobTimestamp));
        targetSelector.addGoal(2, new OwnerFightGoal(LivingEntity::getLastHurtMob, LivingEntity::getLastHurtMobTimestamp));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new WildTargetGoal());
        targetSelector.addGoal(4, new GuardGoal());
    }

    protected void registerCompanionGoals(double speed) {
        registerCompanionGoals(speed, FOLLOW_START, FOLLOW_STOP);
    }

    protected void registerCompanionGoals(double speed, double start, double stop) {
        goalSelector.addGoal(4, new FollowKeeperGoal(speed, start, stop));
        goalSelector.addGoal(4, new TravelGoal(this, speed));
    }

    protected float footprint() {
        return getBbWidth() / 2.0f;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getVehicle() == this) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        // Player.interactOn empties the hand after an item's own entity use, which would eat the bound locket
        if (stack.getItem() instanceof BindingItem) {
            return stack.interactLivingEntity(player, this, hand);
        }
        if (hand == InteractionHand.MAIN_HAND && getOwnerUUID() != null && !player.isSecondaryUseActive() && atDoor(player)) {
            if (player instanceof ServerPlayer visitor) {
                letIn(visitor);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!player.getUUID().equals(getOwnerUUID())) {
            return super.mobInteract(player, hand);
        }
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide) {
                setStaying(!staying());
                String key = staying() ? "message.beastwright.keeper.stay" : "message.beastwright.keeper.follow";
                player.displayClientMessage(Component.translatable(key, getName()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if ((stack.is(Items.IRON_INGOT) || stack.is(Items.COPPER_INGOT)) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(INGOT_HEAL);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        if (tickCount <= 1 && getOwnerUUID() != null && level() instanceof ServerLevel server
                && TamedBosses.get(server.getServer()).stale(this)) {
            discard();
            return;
        }
        super.tick();
        if (tickCount % 20 == 0 && getOwnerUUID() != null && level() instanceof ServerLevel server) {
            TamedBosses.get(server.getServer()).seen(this);
        }
        if (!level().isClientSide) {
            tickCrew();
            if (settled()) {
                holdUp();
            }
        }
    }

    // The flying check only looks for blocks under a player, so a server would kick anyone standing on the boss.
    // While it sinks the player's own client lags behind, up to half a block above it
    private void holdUp() {
        for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(12.0))) {
            if (!level().getEntityCollisions(player, player.getBoundingBox().move(0.0, -1.0, 0.0)).isEmpty()) {
                player.verticalCollisionBelow = true;
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.KILLED && getOwnerUUID() != null && level() instanceof ServerLevel server) {
            TamedBosses.get(server.getServer()).breakDown(this);
        }
        super.remove(reason);
    }

    @Override
    public CompoundTag saveWithoutId(CompoundTag tag) {
        CompoundTag saved = super.saveWithoutId(tag);
        if (getOwnerUUID() != null && level() instanceof ServerLevel server) {
            TamedBosses.get(server.getServer()).snapshot(this, saved);
        }
        return saved;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (getOwnerUUID() != null) {
            tag.putUUID("Owner", getOwnerUUID());
        }
        tag.putBoolean("Staying", staying());
        tag.putInt("Generation", generation);
        tag.putString("Course", course.getSerializedName());
        if (heading != null) {
            tag.putInt("Heading", heading.ordinal());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : taggedOwner());
        entityData.set(DATA_STAYING, tag.getBoolean("Staying"));
        generation = tag.getInt("Generation");
        course = Course.CODEC.byName(tag.getString("Course"), Course.STILL);
        heading = tag.contains("Heading") ? Direction8.values()[tag.getInt("Heading")] : null;
        crewAt = tickCount;
    }

    private Optional<UUID> taggedOwner() {
        return getTags().stream()
                .filter(t -> t.startsWith(BindingItem.OWNER_PREFIX))
                .map(t -> UUID.fromString(t.substring(BindingItem.OWNER_PREFIX.length())))
                .findFirst();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !tamed();
    }

    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return !tamed();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !tamed() && super.canBeSeenAsEnemy();
    }

    @Override
    protected boolean shouldDropLoot() {
        return !tamed() && super.shouldDropLoot();
    }

    @Override
    public boolean shouldDropExperience() {
        return !tamed() && super.shouldDropExperience();
    }

    private class WildTargetGoal extends NearestAttackableTargetGoal<Player> {
        WildTargetGoal() {
            super(LairKeeper.this, Player.class, true);
        }

        @Override
        public boolean canUse() {
            return !tamed() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !tamed() && super.canContinueToUse();
        }
    }

    private class GuardGoal extends NearestAttackableTargetGoal<Mob> {
        GuardGoal() {
            super(LairKeeper.this, Mob.class, 10, true, false, e -> e instanceof Enemy && distanceToSqr(e) <= GUARD_RANGE * GUARD_RANGE);
        }

        @Override
        public boolean canUse() {
            return tamed() && super.canUse();
        }

        @Override
        protected AABB getTargetSearchArea(double distance) {
            return LairKeeper.this.getBoundingBox().inflate(GUARD_RANGE);
        }
    }

    private class OwnerFightGoal extends TargetGoal {
        private final Function<LivingEntity, LivingEntity> foe;
        private final ToIntFunction<LivingEntity> time;
        private int timestamp;

        OwnerFightGoal(Function<LivingEntity, LivingEntity> foe, ToIntFunction<LivingEntity> time) {
            super(LairKeeper.this, false);
            this.foe = foe;
            this.time = time;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = getOwner();
            if (owner == null || time.applyAsInt(owner) == timestamp) {
                return false;
            }
            targetMob = foe.apply(owner);
            return canAttack(targetMob, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            LivingEntity owner = getOwner();
            if (owner != null) {
                timestamp = time.applyAsInt(owner);
            }
            mob.setTarget(targetMob);
            super.start();
        }
    }

    private class FollowKeeperGoal extends Goal {
        private final double speed;
        private final double start;
        private final double stop;
        private int recalculate;

        FollowKeeperGoal(double speed, double start, double stop) {
            this.speed = speed;
            this.start = start;
            this.stop = stop;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return beyond(start);
        }

        @Override
        public boolean canContinueToUse() {
            return beyond(stop);
        }

        private boolean beyond(double distance) {
            LivingEntity owner = getOwner();
            return owner != null && !owner.isSpectator() && !staying() && getTarget() == null
                    && distanceToSqr(owner) > distance * distance;
        }

        @Override
        public void start() {
            recalculate = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity owner = getOwner();
            if (owner == null) {
                return;
            }
            getLookControl().setLookAt(owner, 10.0f, getMaxHeadXRot());
            if (--recalculate > 0) {
                return;
            }
            recalculate = adjustedTickDelay(10);
            if (distanceToSqr(owner) >= TELEPORT_AT * TELEPORT_AT) {
                teleportNear(owner);
            } else {
                getNavigation().moveTo(owner, speed);
            }
        }

        private void teleportNear(LivingEntity owner) {
            int near = Mth.ceil(footprint()) + 1;
            int far = near + 2;
            for (int i = 0; i < 16; i++) {
                int dx = random.nextIntBetweenInclusive(-far, far);
                int dz = random.nextIntBetweenInclusive(-far, far);
                if (Math.abs(dx) < near && Math.abs(dz) < near) {
                    continue;
                }
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos pos = owner.blockPosition().offset(dx, dy, dz);
                    Vec3 at = Vec3.atBottomCenterOf(pos);
                    AABB box = getDimensions(getPose()).makeBoundingBox(at);
                    if (level().noCollision(LairKeeper.this, box)
                            && (isNoGravity() || !level().noCollision(LairKeeper.this, box.move(0.0, -1.0, 0.0)))) {
                        moveTo(at.x, at.y, at.z, getYRot(), getXRot());
                        getNavigation().stop();
                        return;
                    }
                }
            }
        }
    }
}
