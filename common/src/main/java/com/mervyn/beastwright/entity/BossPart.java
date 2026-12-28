package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.registry.BWEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BossPart extends Entity {

    public record Shape(String name, float width, float height, double x, double y, double z) {
    }

    private static final EntityDataAccessor<Integer> DATA_BOSS = SynchedEntityData.defineId(BossPart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_INDEX = SynchedEntityData.defineId(BossPart.class, EntityDataSerializers.INT);

    private final InterpolationHandler followsBoss = new InterpolationHandler(this) {
        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {
        }
    };
    @Nullable
    private LairBoss boss;
    @Nullable
    private Shape shape;

    public BossPart(EntityType<? extends BossPart> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    BossPart(LairBoss boss, int index) {
        this(BWEntities.BOSS_PART.get(), boss.level());
        this.boss = boss;
        entityData.set(DATA_BOSS, boss.getId());
        entityData.set(DATA_INDEX, index);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BOSS, 0);
        builder.define(DATA_INDEX, 0);
    }

    @Nullable
    public LairBoss boss() {
        return boss;
    }

    @Nullable
    public Shape shape() {
        return shape;
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            boss = level().getEntity(entityData.get(DATA_BOSS)) instanceof LairBoss found ? found : null;
            if (boss != null) {
                follow();
            }
        } else if (boss == null || boss.isRemoved()) {
            discard();
        }
    }

    void follow() {
        List<Shape> shapes = boss.parts();
        int index = entityData.get(DATA_INDEX);
        Shape next = index < shapes.size() ? shapes.get(index) : null;
        if (next == null) {
            shape = null;
            return;
        }
        if (!next.equals(shape)) {
            shape = next;
            refreshDimensions();
        }
        float yaw = boss.yBodyRot * Mth.DEG_TO_RAD;
        double cos = Mth.cos(yaw);
        double sin = Mth.sin(yaw);
        setPos(boss.getX() + shape.x() * cos - shape.z() * sin, boss.getY() + shape.y(), boss.getZ() + shape.x() * sin + shape.z() * cos);
        setYRot(boss.getYHeadRot());
        setXRot(boss.getXRot());
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return shape == null ? super.getDimensions(pose) : EntityDimensions.scalable(shape.width(), shape.height());
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return followsBoss;
    }

    @Override
    public boolean isAlwaysTicking() {
        return level().isClientSide();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && shape != null && boss != null && boss.isAlive() && boss.partsPickable();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return shape != null && boss != null && boss.partsSolid();
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || boss == entity;
    }

    @Override
    public Entity getRootVehicle() {
        return boss == null ? super.getRootVehicle() : boss.getRootVehicle();
    }

    @Override
    public Component getName() {
        return boss == null ? super.getName() : boss.getName();
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return boss == null ? null : boss.getPickResult();
    }

    @Override
    public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
        return boss != null && source.getEntity() != boss && boss.hurtServer(server, source, amount);
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (boss == null || !(attacker instanceof Player player)) {
            return false;
        }
        player.attack(boss);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return boss == null ? InteractionResult.PASS : player.interactOn(boss, hand, boss.position());
    }

    @Override
    public void igniteForTicks(int ticks) {
        if (boss != null) {
            boss.igniteForTicks(ticks);
        }
    }

    @Override
    public int getRemainingFireTicks() {
        return boss == null ? 0 : boss.getRemainingFireTicks();
    }

    @Override
    public void setRemainingFireTicks(int ticks) {
        if (boss != null) {
            boss.setRemainingFireTicks(ticks);
        }
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
