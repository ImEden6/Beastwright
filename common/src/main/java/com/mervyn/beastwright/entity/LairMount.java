package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.registry.BWSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class LairMount extends LairKeeper implements PlayerRideableJumping {

    public static final int STATE_GROUNDED = 0;
    public static final int STATE_TAKING_OFF = 1;
    public static final int STATE_AIRBORNE = 2;
    public static final int STATE_LANDING = 3;

    private static final EntityDataAccessor<Integer> DATA_FLIGHT_STATE = SynchedEntityData.defineId(LairMount.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SADDLED = SynchedEntityData.defineId(LairMount.class, EntityDataSerializers.BOOLEAN);

    private static final int RIDER_ATTACK_COOLDOWN = 80;
    private static final int MOUNT_DELAY = 10;
    private static final int AIM_TICKS = 30;
    private static final float AIM_ANGLE = 30.0f;
    private static final int SLOW_FALL_TICKS = 1200;
    private static final float WALK_SPEED = 0.16f;
    private static final float TURN = 8.0f;
    private static final double RISE = 0.24;
    private static final double STEER = 0.12;
    private static final double RIDER_HEADROOM = 1.2;

    protected record Flight(int liftOff, int takeoff, int touchdown, int landing, int longest, double kick, float volume) {
    }

    private final Flight flight;
    protected int flightCooldown = 120;
    private int flightStateTicks;
    private int riderCooldown;
    private int aimTicks;
    @Nullable
    private Player faller;
    @Nullable
    private Vec3 renderedSeat;
    private boolean freeLook;

    protected LairMount(EntityType<? extends LairMount> type, Level level, Flight flight) {
        super(type, level);
        this.flight = flight;
    }

    protected abstract Vec3 seat(boolean lifted);

    public abstract void triggerAttack(int attack);

    protected abstract void startRiderAttack();

    protected abstract void tickRiderAttack(ServerLevel server, Player rider);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLIGHT_STATE, STATE_GROUNDED);
        builder.define(DATA_SADDLED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FLIGHT_STATE.equals(key)) {
            refreshDimensions();
        }
    }

    public int flightState() {
        return entityData.get(DATA_FLIGHT_STATE);
    }

    public void setFlightState(int state) {
        entityData.set(DATA_FLIGHT_STATE, state);
        flightStateTicks = 0;
        setNoGravity(state == STATE_AIRBORNE);
    }

    private boolean lifted() {
        return flightState() == STATE_AIRBORNE || flightState() == STATE_TAKING_OFF && isNoGravity();
    }

    @Override
    public boolean isSaddled() {
        return entityData.get(DATA_SADDLED);
    }

    public boolean isSaddleable() {
        return isAlive() && getOwnerUUID() != null;
    }

    public void equipSaddle(ItemStack stack, @Nullable SoundSource source) {
        entityData.set(DATA_SADDLED, true);
        if (source != null) {
            level().playSound(null, this, SoundEvents.HORSE_SADDLE.value(), source, 0.8f, 0.8f);
        }
    }

    public boolean ridden() {
        return getControllingPassenger() instanceof Player;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (isAlive() && isSaddled() && getFirstPassenger() instanceof Player player && player.getUUID().equals(getOwnerUUID())) {
            return player;
        }
        return super.getControllingPassenger();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isSaddled() || !player.getUUID().equals(getOwnerUUID())) {
            InteractionResult used = super.mobInteract(player, hand);
            if (used.consumesAction() || isSaddled() || !isSaddleable() || !stack.is(Items.SADDLE)) {
                return used;
            }
            if (!level().isClientSide()) {
                equipSaddle(stack, SoundSource.NEUTRAL);
                stack.consume(1, player);
                gameEvent(GameEvent.EQUIP);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (!stack.is(Items.SHEARS)) {
                return super.mobInteract(player, hand);
            }
            if (!level().isClientSide()) {
                entityData.set(DATA_SADDLED, false);
                player.getInventory().placeItemBackInInventory(new ItemStack(Items.SADDLE));
                stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
                level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) {
            InteractionResult used = super.mobInteract(player, hand);
            if (used.consumesAction()) {
                return used;
            }
        }
        if (isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        refreshDimensions();
        if (!level().isClientSide() && ridden()) {
            calmDown();
            goalSelector.getAvailableGoals().forEach(WrappedGoal::stop);
            updateControlFlags();
            triggerAttack(0);
            riderCooldown = MOUNT_DELAY;
            aimTicks = 0;
            MobEffectInstance falling = ((Player) passenger).getEffect(MobEffects.SLOW_FALLING);
            if (falling != null && !falling.isVisible()) {
                ((Player) passenger).removeEffect(MobEffects.SLOW_FALLING);
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        refreshDimensions();
        if (!level().isClientSide() && passenger instanceof Player player) {
            triggerAttack(0);
            updateControlFlags();
            if (!onGround() && !player.hasEffect(MobEffects.SLOW_FALLING)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallTicks(player), 0, false, false, true));
                player.setOnGround(false);
                faller = player;
            }
        }
    }

    private int slowFallTicks(Player player) {
        Vec3 from = player.position();
        Vec3 ground = level().clip(new ClipContext(from, from.subtract(0.0, 400.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player)).getLocation();
        return Math.min(SLOW_FALL_TICKS, 100 + (int) (from.distanceTo(ground) * 4.0));
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (!onGround()) {
            return passenger.position();
        }
        for (int turn = 90; turn <= 360; turn += 90) {
            Vec3 side = getCollisionHorizontalEscapeVector(getBbWidth() + 1.0, passenger.getBbWidth(), getYRot() + turn);
            for (int dy = 1; dy >= -1; dy--) {
                Vec3 at = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), BlockPos.containing(position().add(side).add(0.0, dy, 0.0)), false);
                if (at != null) {
                    return at;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // Vanilla turns the AI off while a player steers, and flight and rider attacks run in it
    @Override
    public boolean isEffectiveAi() {
        return !level().isClientSide() && !isNoAi();
    }

    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        boolean free = !ridden();
        if (!free) {
            goalSelector.setControlFlag(Goal.Flag.MOVE, false);
            goalSelector.setControlFlag(Goal.Flag.JUMP, false);
            goalSelector.setControlFlag(Goal.Flag.LOOK, false);
        }
        targetSelector.setControlFlag(Goal.Flag.TARGET, free);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions own = super.getDefaultDimensions(pose);
        boolean flying = flightState() == STATE_TAKING_OFF || flightState() == STATE_AIRBORNE;
        return ridden() ? EntityDimensions.scalable(own.width(), (float) (seat(flying).y + RIDER_HEADROOM)) : own;
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !(level().isClientSide() && isLocalInstanceAuthoritative());
    }

    public void setRenderedSeat(Vec3 seat) {
        renderedSeat = seat;
    }

    public void setFreeLook(boolean freeLook) {
        this.freeLook = freeLook;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        Vec3 seat = renderedSeat == null ? seat(lifted()) : renderedSeat;
        return seat.yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (passenger instanceof LivingEntity living) {
            living.yBodyRot = yBodyRot;
        }
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return WALK_SPEED;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        if (flightState() != STATE_GROUNDED) {
            return Vec3.ZERO;
        }
        return new Vec3(player.xxa * 0.5, 0.0, player.zza > 0.0f ? player.zza : player.zza * 0.4);
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        if (isLocalInstanceAuthoritative()) {
            aimTicks = player.swinging ? AIM_TICKS : Math.max(0, aimTicks - 1);
            if (!freeLook || aimTicks > 0 || player.xxa != 0.0f || player.zza != 0.0f || activeAttack() != 0) {
                setYRot(Mth.approachDegrees(getYRot(), player.getYRot(), TURN));
            }
            if (lifted()) {
                setDeltaMovement(getDeltaMovement().lerp(heading(player), STEER));
            }
        }
        yHeadRot = getYRot();
        yBodyRot = getYRot();
    }

    private Vec3 heading(Player player) {
        if (flightState() == STATE_TAKING_OFF) {
            return new Vec3(0.0, RISE, 0.0);
        }
        Vec3 side = Vec3.directionFromRotation(0.0f, player.getYRot() - 90.0f).scale(player.xxa * 0.4);
        return player.getLookAngle().scale(player.zza > 0.0f ? player.zza : player.zza * 0.4).add(side)
                .scale(getAttributeValue(Attributes.FLYING_SPEED));
    }

    @Override
    public void travel(Vec3 input) {
        if (!ridden() || !lifted()) {
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public void lerpMotion(Vec3 movement) {
        if (!ridden() || !isLocalInstanceAuthoritative()) {
            super.lerpMotion(movement);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (faller != null && (faller.onGround() || faller.isInWater() || faller.isPassenger() || !faller.isAlive())) {
            faller.removeEffect(MobEffects.SLOW_FALLING);
            faller = null;
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        tickFlight(server);
        if (riderCooldown > 0) {
            riderCooldown--;
        }
        if (!(getControllingPassenger() instanceof Player rider)) {
            return;
        }
        if (activeAttack() != 0) {
            tickRiderAttack(server, rider);
        } else if (flightState() != STATE_GROUNDED && flightState() != STATE_AIRBORNE) {
            aimTicks = 0;
        } else if (aimTicks > 0 || rider.swinging && riderCooldown == 0) {
            aimTicks = aimTicks > 0 ? aimTicks - 1 : AIM_TICKS;
            if (aimTicks == 0 || Mth.degreesDifferenceAbs(getYRot(), rider.getYRot()) < AIM_ANGLE) {
                aimTicks = 0;
                riderCooldown = RIDER_ATTACK_COOLDOWN;
                startRiderAttack();
            }
        }
    }

    private void tickFlight(ServerLevel server) {
        flightStateTicks++;
        switch (flightState()) {
            case STATE_TAKING_OFF -> {
                if (flightStateTicks == flight.liftOff) {
                    setNoGravity(true);
                    server.playSound(null, getX(), getY(), getZ(), BWSounds.MOUNT_TAKEOFF.get(), SoundSource.HOSTILE, flight.volume, 1.0f);
                    setDeltaMovement(getDeltaMovement().x, flight.kick, getDeltaMovement().z);
                    hurtMarked = !ridden();
                } else if (flightStateTicks > flight.liftOff && flightStateTicks < flight.takeoff) {
                    setDeltaMovement(getDeltaMovement().x * 0.9, 0.22, getDeltaMovement().z * 0.9);
                }
                if (flightStateTicks >= flight.takeoff) {
                    setFlightState(STATE_AIRBORNE);
                }
            }
            case STATE_AIRBORNE -> {
                setNoGravity(true);
                boolean done = ridden() ? onGround() : flightStateTicks >= flight.longest || tamed() && getTarget() == null;
                if (done && activeAttack() == 0) {
                    setFlightState(STATE_LANDING);
                }
            }
            case STATE_LANDING -> {
                setNoGravity(false);
                if (flightStateTicks == flight.touchdown) {
                    server.playSound(null, getX(), getY(), getZ(), BWSounds.MOUNT_LAND.get(), SoundSource.HOSTILE, flight.volume * 0.85f, 1.0f);
                }
                if (flightStateTicks >= flight.landing || flightStateTicks > flight.touchdown && onGround()) {
                    setFlightState(STATE_GROUNDED);
                    flightCooldown = 140 + random.nextInt(80);
                }
            }
            default -> {
                setNoGravity(false);
                if (flightCooldown > 0) {
                    flightCooldown--;
                }
            }
        }
    }

    protected Vec3 riderAim(Player rider, double range) {
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(rider, e -> e instanceof LivingEntity living && strikes(living), range);
        return hit instanceof EntityHitResult mob ? mob.getEntity().getBoundingBox().getCenter() : hit.getLocation();
    }

    @Override
    public boolean canJump() {
        return isSaddled() && flightState() == STATE_GROUNDED;
    }

    @Override
    public void onPlayerJump(int power) {
    }

    @Override
    public void handleStartJump(int power) {
        setFlightState(STATE_TAKING_OFF);
    }

    @Override
    public void handleStopJump() {
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Saddled", isSaddled());
        output.putBoolean("Flying", lifted());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(DATA_SADDLED, input.getBooleanOr("Saddled", false));
        if (input.getBooleanOr("Flying", false)) {
            setFlightState(STATE_AIRBORNE);
        }
    }
}
