package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class OrreryLeviathan extends LairBoss {

    public static final int ATK_NONE = 0;
    public static final int ATK_CELESTIAL_DIVE = 1;
    public static final int ATK_WING_NOVA_PULSE = 2;
    public static final int ATK_COMET_TAIL_LASH = 3;
    public static final int ATK_MAW_BEAM = 4;

    public static final int CELESTIAL_DIVE_MAX_TICKS = 48;
    private static final int WING_NOVA_PULSE_TICKS = 56;
    private static final int COMET_TAIL_LASH_TICKS = 40;
    private static final int MAW_BEAM_TICKS = 56;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(OrreryLeviathan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(OrreryLeviathan.class, EntityDataSerializers.INT);

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/orrery_leviathan/boss")
    );
    private static final ResourceLocation MAW_BEAM_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "orrery_maw_beam");
    private static final ResourceLocation NOVA_RING_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "orrery_nova_ring");

    private static final RawAnimation IDLE_HOVER = RawAnimation.begin().thenLoop("idle_hover");
    private static final RawAnimation GLIDE_SWIM = RawAnimation.begin().thenLoop("glide_swim");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("orrery_collapse_death");
    private static final RawAnimation CELESTIAL_DIVE = RawAnimation.begin().thenLoop("celestial_dive");
    private static final RawAnimation WING_NOVA_PULSE = RawAnimation.begin().thenPlay("wing_nova_pulse");
    private static final RawAnimation COMET_TAIL_LASH = RawAnimation.begin().thenPlay("comet_tail_lash");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("body_left", 4.0f, 3.4f, 1.6, 3.8, 0.2),
            new BossPart.Shape("body_right", 4.0f, 3.4f, -1.6, 3.8, 0.2),
            new BossPart.Shape("chest", 3.0f, 3.0f, 0.0, 4.6, 2.4),
            new BossPart.Shape("hips", 3.0f, 3.0f, 0.0, 4.2, -1.8),
            new BossPart.Shape("head", 2.4f, 1.8f, 0.0, 4.6, 5.2),
            new BossPart.Shape("tail", 1.2f, 1.2f, 0.0, 4.6, -4.4)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int serverAttackTicks;
    private int deathTicks;
    private OrreryMawBeam activeBeam;

    public OrreryLeviathan(EntityType<? extends OrreryLeviathan> type, Level level) {
        super(type, level);
        this.xpReward = 260;
        this.moveControl = new FlyingMoveControl(this, 18, true);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 420.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FLYING_SPEED, 0.42)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LeviathanAttackGoal());
        goalSelector.addGoal(2, new LeviathanOrbitGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int activeAttack() {
        return entityData.get(DATA_ATTACK);
    }

    @Override
    protected List<BossPart.Shape> parts() {
        return PARTS;
    }

    public int attackTick() {
        return entityData.get(DATA_ATTACK_TICK);
    }

    public void triggerAttack(int attack) {
        if (activeAttack() == ATK_MAW_BEAM && attack != ATK_MAW_BEAM) {
            endActiveBeam();
        }
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
        serverAttackTicks = 0;
    }

    public static int maxAttackDuration(int attack) {
        return switch (attack) {
            case ATK_CELESTIAL_DIVE -> CELESTIAL_DIVE_MAX_TICKS;
            case ATK_WING_NOVA_PULSE -> WING_NOVA_PULSE_TICKS;
            case ATK_COMET_TAIL_LASH -> COMET_TAIL_LASH_TICKS;
            case ATK_MAW_BEAM -> MAW_BEAM_TICKS;
            default -> 0;
        };
    }

    private void endActiveBeam() {
        if (activeBeam != null) {
            if (activeBeam.isAlive()) {
                activeBeam.discard();
            }
            activeBeam = null;
        }
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return BOSS_LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6.0);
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        int atk = activeAttack();
        if (atk != ATK_NONE) {
            serverAttackTicks++;
            int cap = maxAttackDuration(atk);
            if (cap <= 0 || serverAttackTicks > cap) {
                endActiveBeam();
                triggerAttack(ATK_NONE);
            }
        } else if (attackCooldown > 0) {
            attackCooldown--;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            endActiveBeam();
            playSound(SoundEvents.BEACON_DEACTIVATE, 1.8f, 0.65f);
            playSound(SoundEvents.BELL_RESONATE, 1.6f, 0.55f);
        }
        if (deathTicks == 27) {
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.6f);
        }
        if (deathTicks == 39) {
            playSound(SoundEvents.ANVIL_LAND, 1.8f, 0.55f);
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.65f);
        }
        if (deathTicks >= 72 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<OrreryLeviathan> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.004) {
                return state.setAndContinue(GLIDE_SWIM);
            }
            return state.setAndContinue(IDLE_HOVER);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<OrreryLeviathan> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_CELESTIAL_DIVE -> state.setAndContinue(CELESTIAL_DIVE);
                case ATK_WING_NOVA_PULSE, ATK_MAW_BEAM -> state.setAndContinue(WING_NOVA_PULSE);
                case ATK_COMET_TAIL_LASH -> state.setAndContinue(COMET_TAIL_LASH);
                default -> PlayState.STOP;
            };
        });
        action.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private void spawnNovaRing(ServerLevel server) {
        BuiltInRegistries.ENTITY_TYPE.getOptional(NOVA_RING_ID).ifPresent(type -> {
            Entity entity = type.create(server);
            if (entity instanceof OrreryNovaRing ring) {
                LivingEntity target = getTarget();
                double top = getY() + 2.5;
                double y = target != null ? Mth.clamp(target.getY(0.5), getY() - 8.0, top) : top;
                ring.moveTo(getX(), y, getZ());
                ring.configure(this, OrreryNovaRing.DEFAULT_DURATION);
                server.addFreshEntity(ring);
            }
        });
    }

    private OrreryMawBeam spawnMawBeam(ServerLevel server, LivingEntity target, int durationTicks) {
        Optional<EntityType<?>> opt = BuiltInRegistries.ENTITY_TYPE.getOptional(MAW_BEAM_ID);
        if (opt.isEmpty()) {
            return null;
        }
        Entity created = opt.get().create(server);
        if (created instanceof OrreryMawBeam beam) {
            Vec3 origin = OrreryMawBeam.anchorFor(this);
            Vec3 dir = target != null ? target.getEyePosition().subtract(origin) : getLookAngle();
            if (dir.lengthSqr() < 1e-6) {
                dir = new Vec3(0.0, 0.0, 1.0);
            }
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
            float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
            beam.moveTo(origin.x, origin.y, origin.z);
            beam.configure(this, yaw, pitch, durationTicks);
            server.addFreshEntity(beam);
            return beam;
        }
        return null;
    }

    private class LeviathanOrbitGoal extends Goal {
        LeviathanOrbitGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            double angle = (tickCount * 0.025) % (Math.PI * 2.0);
            double radius = 12.0;
            double tx = target.getX() + Math.cos(angle) * radius;
            double ty = target.getY() + 5.0 + Math.sin(tickCount * 0.05) * 1.2;
            double tz = target.getZ() + Math.sin(angle) * radius;
            getNavigation().moveTo(tx, ty, tz, 1.0);
            getLookControl().setLookAt(target, 20.0f, 20.0f);
        }
    }

    private class LeviathanAttackGoal extends Goal {
        private int tick;
        private int duration;
        private Vec3 diveDir = Vec3.ZERO;
        private final Set<Integer> diveHits = new HashSet<>();

        LeviathanAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 34.0;
        }

        @Override
        public boolean canContinueToUse() {
            return tick < duration && activeAttack() != ATK_NONE;
        }

        @Override
        public void start() {
            getNavigation().stop();
            diveHits.clear();
            LivingEntity target = getTarget();
            double dist = target == null ? 14.0 : distanceTo(target);
            float roll = random.nextFloat();
            int atk;
            if (dist <= 9.5 && roll < 0.45f) {
                atk = ATK_COMET_TAIL_LASH;
            } else if (dist >= 11.0 && roll < 0.35f) {
                atk = ATK_CELESTIAL_DIVE;
            } else if (roll < 0.70f || dist > 13.0) {
                atk = ATK_MAW_BEAM;
            } else {
                atk = ATK_WING_NOVA_PULSE;
            }
            if (atk == ATK_CELESTIAL_DIVE && target != null) {
                Vec3 diff = target.position().add(0.0, 1.0, 0.0).subtract(position());
                diveDir = diff.lengthSqr() > 1e-4 ? diff.normalize() : getLookAngle();
            } else {
                diveDir = getLookAngle();
            }
            duration = maxAttackDuration(atk);
            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            endActiveBeam();
            triggerAttack(ATK_NONE);
            attackCooldown = 34 + random.nextInt(22);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            tick++;
            entityData.set(DATA_ATTACK_TICK, tick);
            LivingEntity target = getTarget();
            int atk = activeAttack();
            if (target != null && atk != ATK_CELESTIAL_DIVE) {
                float speed = atk == ATK_MAW_BEAM ? 10.0f : 24.0f;
                getLookControl().setLookAt(target, speed, 24.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }

            switch (atk) {
                case ATK_CELESTIAL_DIVE -> {
                    if (tick == 1) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.6f, 0.75f);
                    }
                    if (tick >= 6 && tick <= 36) {
                        if (target != null && tick <= 14) {
                            Vec3 toTarget = target.position().add(0.0, 1.0, 0.0).subtract(position());
                            if (toTarget.lengthSqr() > 1e-4) {
                                diveDir = diveDir.lerp(toTarget.normalize(), 0.2).normalize();
                            }
                        }
                        setDeltaMovement(diveDir.scale(0.85));
                        hurtMarked = true;
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5), OrreryLeviathan.this::strikes)) {
                            if (diveHits.add(e.getId())) {
                                e.hurt(damageSources().mobAttack(OrreryLeviathan.this), 16.0f);
                                e.push(diveDir.x * 1.4, 0.45, diveDir.z * 1.4);
                                e.hurtMarked = true;
                            }
                        }
                    } else if (tick == 37) {
                        setDeltaMovement(0.0, 0.35, 0.0);
                        hurtMarked = true;
                    }
                }
                case ATK_WING_NOVA_PULSE -> {
                    if (tick == 15) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6f, 1.15f);
                    }
                    if (tick == 22) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.8f, 0.9f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.6f, 0.8f);
                        spawnNovaRing(server);
                    }
                }
                case ATK_MAW_BEAM -> {
                    if (tick == 15) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5f, 1.25f);
                        activeBeam = spawnMawBeam(server, target, MAW_BEAM_TICKS - 17);
                    }
                    if (tick == 22) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 1.6f, 0.65f);
                    }
                    if (activeBeam != null && activeBeam.isAlive() && target != null) {
                        Vec3 dir = target.getEyePosition().subtract(OrreryMawBeam.anchorFor(OrreryLeviathan.this));
                        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
                        activeBeam.aimAt(yaw, pitch);
                    }
                    if (tick >= MAW_BEAM_TICKS - 1) {
                        endActiveBeam();
                    }
                }
                case ATK_COMET_TAIL_LASH -> {
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6f, 0.65f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.4f, 0.9f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10.0), OrreryLeviathan.this::strikes)) {
                            Vec3 diff = e.position().subtract(position());
                            if (diff.lengthSqr() <= 100.0) {
                                e.hurt(damageSources().mobAttack(OrreryLeviathan.this), 14.0f);
                                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                                Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                                e.push(push.x * 1.5, 0.45, push.z * 1.5);
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
            }
        }
    }
}
