package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.lair.TamedBosses;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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

    private int generation;

    protected LairKeeper(EntityType<? extends LairKeeper> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER, Optional.empty());
        builder.define(DATA_STAYING, false);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return entityData.get(DATA_OWNER).orElse(null);
    }

    public boolean tamed() {
        return getOwnerUUID() != null || getTags().contains(BindingItem.TAMED) || getTags().contains(LairHeartBlockEntity.VAELITH_TAMED);
    }

    public boolean staying() {
        return entityData.get(DATA_STAYING);
    }

    public void setStaying(boolean staying) {
        entityData.set(DATA_STAYING, staying);
        if (staying) {
            calmDown();
            setDeltaMovement(Vec3.ZERO);
        }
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
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return !tamed() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !tamed() && super.canContinueToUse();
            }
        });
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                e -> e instanceof Enemy && distanceToSqr(e) <= GUARD_RANGE * GUARD_RANGE) {
            @Override
            public boolean canUse() {
                return tamed() && super.canUse();
            }

            @Override
            protected AABB getTargetSearchArea(double distance) {
                return getBoundingBox().inflate(GUARD_RANGE);
            }
        });
    }

    protected void registerCompanionGoals(double speed) {
        goalSelector.addGoal(4, new FollowKeeperGoal(speed));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Player.interactOn empties the hand after an item's own entity use, which would eat the bound locket
        if (stack.getItem() instanceof BindingItem) {
            return stack.interactLivingEntity(player, this, hand);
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
                stack.consume(1, player);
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : taggedOwner());
        entityData.set(DATA_STAYING, tag.getBoolean("Staying"));
        generation = tag.getInt("Generation");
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
        private int recalculate;

        FollowKeeperGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return beyond(FOLLOW_START);
        }

        @Override
        public boolean canContinueToUse() {
            return beyond(FOLLOW_STOP);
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
            int near = Mth.ceil(getBbWidth() / 2.0f) + 1;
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
