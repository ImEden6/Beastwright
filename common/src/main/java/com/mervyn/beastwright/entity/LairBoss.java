package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.item.BindingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.ParticleKeyframeData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public abstract class LairBoss extends Monster implements GeoEntity {

    private static final EntityDataAccessor<Long> DATA_FIGHT_ENDS = SynchedEntityData.defineId(LairBoss.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_BAR = SynchedEntityData.defineId(LairBoss.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    protected static final int MOVE_BLEND = 4;
    protected static final int ACTION_BLEND = 2;
    private static final double FLOOR_DROP = 3.0;
    private static final float BODY_TURN = 20.0f;
    private static final int LIGHTS_FLICKER = 12;
    private static final int LIGHTS_OUT = 34;
    private static final double DEAD_FALL = 0.04;
    private static final int CALM_DOWN = 100;
    private static final int RESYNC = 10;
    private static final double WALKING_FROM = 0.03;

    private record Puff(String effect, String locator, Supplier<Vec3> aim, boolean attack) {
    }

    private final List<BossPart> spawnedParts = new ArrayList<>();
    private final List<Puff> puffs = new ArrayList<>();
    protected int renderedAt;
    private int dyingTicks;
    private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), barColor(), BossEvent.BossBarOverlay.PROGRESS);

    protected LairBoss(EntityType<? extends LairBoss> type, Level level) {
        super(type, level);
        bossBar.setVisible(false);
        entityData.set(DATA_BAR, Optional.of(EntityReference.of(bossBar.getId())));
        this.lookControl = new LookControl(this) {
            @Override
            public void tick() {
                if (activeAttack() == 0 || isLookingAtTarget()) {
                    super.tick();
                }
            }
        };
    }

    public abstract int activeAttack();

    protected abstract BossEvent.BossBarColor barColor();

    protected boolean showsBar() {
        return true;
    }

    public Identifier barArt() {
        return EntityType.getKey(getType());
    }

    protected float barProgress() {
        return getHealth() / getMaxHealth();
    }

    public Optional<UUID> barId() {
        return entityData.get(DATA_BAR).map(EntityReference::getUUID);
    }

    public boolean tamed() {
        return entityTags().contains(BindingItem.TAMED) || entityTags().contains(LairHeartBlockEntity.VAELITH_TAMED);
    }

    public float dealt(float damage) {
        return tamed() ? damage : damage * BWConfig.get().strength(getType()).damage();
    }

    @Override
    public int getArmorValue() {
        return tamed() ? super.getArmorValue() : Math.round(super.getArmorValue() * BWConfig.get().strength(getType()).armour());
    }

    // Minecraft stops max health at 1024, so more health means losing less of it
    @Override
    protected float getDamageAfterArmorAbsorb(DamageSource source, float amount) {
        float taken = super.getDamageAfterArmorAbsorb(source, amount);
        if (tamed()) {
            return taken;
        }
        BWConfig config = BWConfig.get();
        double reach = getAttributeValue(Attributes.FOLLOW_RANGE);
        long players = level().players().stream().filter(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) < reach * reach).count();
        return taken / (config.strength(getType()).health() * (1.0f + config.healthPerExtraPlayer() * Math.max(players - 1, 0)));
    }

    public boolean fighting() {
        return level().getGameTime() < entityData.get(DATA_FIGHT_ENDS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FIGHT_ENDS, 0L);
        builder.define(DATA_BAR, Optional.empty());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        // the bar's packet goes out now, DATA_FIGHT_ENDS next tick.
        boolean known = fighting();
        long ends = level().getGameTime() + CALM_DOWN;
        if (!showsBar()) {
            entityData.set(DATA_FIGHT_ENDS, 0L);
        } else if (getTarget() instanceof Player && ends - entityData.get(DATA_FIGHT_ENDS) >= RESYNC) {
            entityData.set(DATA_FIGHT_ENDS, ends);
        }
        bossBar.setProgress(barProgress());
        bossBar.setVisible(known && fighting());
    }

    public boolean lightsOut() {
        return dyingTicks > LIGHTS_OUT || dyingTicks > LIGHTS_FLICKER && dyingTicks / 4 % 2 == 1;
    }

    protected void dropDead(int from) {
        if (!level().isClientSide() && dyingTicks > from) {
            move(MoverType.SELF, new Vec3(0.0, (from - dyingTicks) * DEAD_FALL, 0.0));
        }
    }

    protected void puff(KeyFrameEvent<?, ParticleKeyframeData> event) {
        puff(event, event.keyframeData().getLocatorName(), () -> null, false);
    }

    protected void puffAttack(KeyFrameEvent<?, ParticleKeyframeData> event) {
        puffAttack(event, event.keyframeData().getLocatorName(), () -> null);
    }

    protected void puffAttack(KeyFrameEvent<?, ParticleKeyframeData> event, String locator, Supplier<Vec3> aim) {
        puff(event, locator, aim, true);
    }

    private void puff(KeyFrameEvent<?, ParticleKeyframeData> event, String locator, Supplier<Vec3> aim, boolean attack) {
        puffs.add(new Puff(event.keyframeData().getEffect(), locator, aim, attack));
    }

    private void puffed(Puff puff) {
        if (!puff.attack() || !isDeadOrDying()) {
            ClientFxBridge.onParticleKeyframe(this, puff.effect(), puff.locator(), puff.aim());
        }
    }

    public boolean partsPickable() {
        return isPickable();
    }

    public boolean partsSolid() {
        return canBeCollidedWith(null);
    }

    @Nullable
    protected Gait gait() {
        return null;
    }

    public abstract ResourceKey<LootTable> getDefaultLootTable();

    public abstract AABB getBoundingBoxForCulling();

    @Override
    protected void dropFromLootTable(ServerLevel server, DamageSource source, boolean playerKilled) {
        Optional<ResourceKey<LootTable>> own = getLootTable();
        dropFromLootTable(server, source, playerKilled, own.equals(getType().getDefaultLootTable()) ? getDefaultLootTable() : own.orElseThrow());
    }

    protected float walkSpeed() {
        return 1.0f;
    }

    protected void step() {
        if (!isSilent()) {
            level().playLocalSound(getX(), getY(), getZ(), gait().step().get(), getSoundSource(), 1.5f, getVoicePitch(), false);
        }
    }

    // GeckoLib only animates bosses on screen, so steps behind the player come from here
    private void stepUnrendered() {
        float last = (tickCount - 1) * walkSpeed() % gait().length();
        float now = tickCount * walkSpeed() % gait().length();
        if (isAlive() && onGround() && Math.hypot(getX() - xo, getZ() - zo) > 0.02 && gait().landed(last, now)) {
            step();
        }
    }

    public boolean unrendered() {
        return tickCount - renderedAt > 3;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (gait() == null) {
            super.playStepSound(pos, state);
        }
    }

    @Override
    protected float getSoundVolume() {
        return 2.0f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    // Without the reset GeckoLib won't replay the same attack until the last one has blended out
    public static PlayState rest(AnimationTest<?> state) {
        state.controller().reset();
        return PlayState.STOP;
    }

    protected boolean moving() {
        Vec3 speed = getDeltaMovement();
        return Math.abs(speed.x) + Math.abs(speed.z) >= WALKING_FROM && walkAnimation.speed() != 0.0f;
    }

    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == Difficulty.PEACEFUL && shouldDespawnInPeaceful()) {
            discard();
        } else {
            super.checkDespawn();
        }
    }

    protected List<BossPart.Shape> parts() {
        return List.of();
    }

    public boolean strikes(LivingEntity e) {
        if (e == this || !e.isAlive()) {
            return false;
        }
        boolean sameFloor = e.getY() >= getY() - FLOOR_DROP && e.getY() <= strikeCeiling();
        return sameFloor || hasLineOfSight(e);
    }

    protected double strikeCeiling() {
        return getBoundingBox().maxY;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && activeAttack() != 0) {
            setYRot(getYHeadRot());
        }
    }

    @Override
    protected void tickHeadTurn(float yRot) {
        if (activeAttack() == 0) {
            super.tickHeadTurn(yRot);
        } else {
            yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), BODY_TURN);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isDeadOrDying()) {
            dyingTicks++;
            bossBar.setProgress(0.0f);
        }
        puffs.forEach(this::puffed);
        puffs.clear();
        if (level() instanceof ServerLevel server) {
            tickParts(server);
        } else if (gait() != null && unrendered()) {
            stepUnrendered();
        }
    }

    private void tickParts(ServerLevel server) {
        int count = isAlive() ? parts().size() : 0;
        while (spawnedParts.size() > count) {
            spawnedParts.removeLast().discard();
        }
        for (int i = 0; i < count; i++) {
            if (i < spawnedParts.size() && !spawnedParts.get(i).isRemoved()) {
                spawnedParts.get(i).follow();
                continue;
            }
            BossPart part = new BossPart(this, i);
            part.follow();
            if (i < spawnedParts.size()) {
                spawnedParts.set(i, part);
            } else {
                spawnedParts.add(part);
            }
            server.addFreshEntity(part);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        spawnedParts.forEach(BossPart::discard);
        spawnedParts.clear();
    }
}
