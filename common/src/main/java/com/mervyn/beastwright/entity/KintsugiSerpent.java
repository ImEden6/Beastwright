package com.mervyn.beastwright.entity;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
import java.util.List;
import java.util.Optional;

public class KintsugiSerpent extends LairBoss {

    public static final int STAGE_1 = 1;
    public static final int STAGE_2 = 2;

    public static final int ATK_NONE = 0;
    public static final int ATK_STRIKE_LUNGE = 1;
    public static final int ATK_HOOD_FLARE_ROAR = 2;
    public static final int ATK_KILN_BREATH = 3;
    public static final int ATK_COIL_CRUSH = 4;
    public static final int ATK_SHARD_BARRAGE = 5;
    public static final int ATK_BURROW_SUBMERGE = 6;
    public static final int ATK_BURROW_EMERGE = 7;
    public static final int ATK_PHASE_TRANSITION = 8;
    public static final int ATK_KINTSUGI_NOVA = 9;
    public static final int ATK_FRENZIED_FLURRY = 10;

    public static final int KILN_BREATH_MAX_TICKS = 64;
    public static final int PHASE_TRANSITION_TICKS = 64;

    private static final EntityDataAccessor<Integer> DATA_ATTACK = SynchedEntityData.defineId(KintsugiSerpent.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK = SynchedEntityData.defineId(KintsugiSerpent.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(KintsugiSerpent.class, EntityDataSerializers.INT);

    private static final ResourceLocation KILN_SHARD_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "kintsugi_kiln_shard");
    private static final ResourceLocation MOLTEN_BEAM_ID = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "kintsugi_molten_beam");

    private static final ResourceKey<LootTable> BOSS_LOOT = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "lair/kintsugi_serpent/boss")
    );

    private static final RawAnimation COILED_IDLE = RawAnimation.begin().thenLoop("coiled_idle");
    private static final RawAnimation SLITHER = RawAnimation.begin().thenLoop("slither");
    private static final RawAnimation SHATTER_DEATH = RawAnimation.begin().thenPlayAndHold("shatter_death");
    private static final RawAnimation STRIKE_LUNGE = RawAnimation.begin().thenPlay("strike_lunge");
    private static final RawAnimation HOOD_FLARE_ROAR = RawAnimation.begin().thenPlay("hood_flare_roar");
    private static final RawAnimation KILN_BREATH = RawAnimation.begin().thenLoop("kiln_breath");
    private static final RawAnimation COIL_CRUSH = RawAnimation.begin().thenPlay("coil_crush");
    private static final RawAnimation SHARD_BARRAGE = RawAnimation.begin().thenPlay("shard_barrage");
    private static final RawAnimation BURROW_SUBMERGE = RawAnimation.begin().thenPlay("burrow_submerge");
    private static final RawAnimation BURROW_EMERGE = RawAnimation.begin().thenPlay("burrow_emerge");
    private static final RawAnimation PHASE_TRANSITION = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation KINTSUGI_NOVA = RawAnimation.begin().thenPlay("kintsugi_nova_eruption");
    private static final RawAnimation FRENZIED_FLURRY = RawAnimation.begin().thenPlay("frenzied_coil_flurry");

    private static final List<BossPart.Shape> PARTS = List.of(
            new BossPart.Shape("head", 2.4f, 1.9f, 0.0, 5.2, 1.3),
            new BossPart.Shape("hood_left", 1.8f, 2.2f, 1.9, 4.2, 0.25),
            new BossPart.Shape("hood_right", 1.8f, 2.2f, -1.9, 4.2, 0.25),
            new BossPart.Shape("coils", 4.0f, 1.0f, 0.0, 0.0, 0.0)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    private int attackCooldown = 30;
    private int deathTicks;
    private int transitionTicks;
    private boolean phaseTransitionTriggered;
    private KintsugiMoltenBeam activeBeam;

    public KintsugiSerpent(EntityType<? extends KintsugiSerpent> type, Level level) {
        super(type, level);
        this.xpReward = 220;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 380.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, ATK_NONE);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_STAGE, STAGE_1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new SerpentAttackGoal());
        goalSelector.addGoal(2, new SerpentChaseGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0f));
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
        int atk = activeAttack();
        boolean underground = atk == ATK_BURROW_SUBMERGE && attackTick() >= 20 || atk == ATK_BURROW_EMERGE && attackTick() < 12;
        return underground ? List.of() : PARTS;
    }

    public int attackTick() {
        return entityData.get(DATA_ATTACK_TICK);
    }

    public int stage() {
        return entityData.get(DATA_STAGE);
    }

    public boolean isStage2() {
        return stage() >= STAGE_2;
    }

    public void setStage(int stage) {
        int clamped = stage >= STAGE_2 ? STAGE_2 : STAGE_1;
        entityData.set(DATA_STAGE, clamped);
        if (clamped >= STAGE_2) {
            phaseTransitionTriggered = true;
            bossBar.setColor(BossEvent.BossBarColor.RED);
        } else {
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
        }
    }

    public void triggerAttack(int attack) {
        if (activeAttack() == ATK_KILN_BREATH && attack != ATK_KILN_BREATH) {
            endActiveBeam();
        }
        entityData.set(DATA_ATTACK, attack);
        entityData.set(DATA_ATTACK_TICK, 0);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        int atk = activeAttack();
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (atk == ATK_PHASE_TRANSITION) {
                amount *= 0.15f;
            } else if (atk == ATK_BURROW_SUBMERGE && attackTick() >= 20) {
                amount *= 0.25f;
            }
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive() && !phaseTransitionTriggered && stage() == STAGE_1 && getHealth() <= getMaxHealth() * 0.5f) {
            beginPhaseTransition();
        }
        return hurt;
    }

    private void beginPhaseTransition() {
        phaseTransitionTriggered = true;
        transitionTicks = 0;
        endActiveBeam();
        getNavigation().stop();
        triggerAttack(ATK_PHASE_TRANSITION);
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
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0);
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

        if (!phaseTransitionTriggered && stage() == STAGE_1 && isAlive() && getHealth() <= getMaxHealth() * 0.5f) {
            beginPhaseTransition();
        }

        int atk = activeAttack();
        if (atk == ATK_PHASE_TRANSITION) {
            tickPhaseTransition();
            return;
        }

        if (atk == ATK_KILN_BREATH && attackTick() >= KILN_BREATH_MAX_TICKS) {
            endActiveBeam();
            triggerAttack(ATK_NONE);
            attackCooldown = isStage2() ? 20 : 28;
        }

        if (attackCooldown > 0 && activeAttack() == ATK_NONE) {
            attackCooldown--;
        }
    }

    private void tickPhaseTransition() {
        transitionTicks++;
        entityData.set(DATA_ATTACK_TICK, transitionTicks);
        getNavigation().stop();

        if (level() instanceof ServerLevel server) {
            if (transitionTicks == 1) {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 1.6f, 0.55f);
            }
            if (transitionTicks == 18) {
                setStage(STAGE_2);
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.HOSTILE, 2.0f, 0.6f);
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6f, 0.65f);
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.8f, 0.7f);
                for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(9.0), this::strikes)) {
                    e.hurt(damageSources().mobAttack(this), 14.0f);
                    e.igniteForTicks(80);
                    Vec3 diff = e.position().subtract(position());
                    Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                    e.push(push.x * 1.6, 0.55, push.z * 1.6);
                    e.hurtMarked = true;
                }
                spawnRadialShards(server, 6, 0.75);
            }
            if (transitionTicks == 53) {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.8f, 0.85f);
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.5f, 0.8f);
            }
        }

        if (transitionTicks >= PHASE_TRANSITION_TICKS) {
            triggerAttack(ATK_NONE);
            attackCooldown = 16;
        }
    }

    @Override
    protected void tickDeath() {
        deathTicks++;
        if (deathTicks == 1) {
            endActiveBeam();
            playSound(SoundEvents.DECORATED_POT_SHATTER, 2.0f, 0.55f);
            playSound(SoundEvents.BELL_RESONATE, 1.6f, 0.5f);
        }
        if (deathTicks == 29) {
            playSound(SoundEvents.DECORATED_POT_SHATTER, 2.0f, 0.75f);
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.65f);
        }
        if (deathTicks >= 64 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stage", stage());
        tag.putBoolean("PhaseTransitionTriggered", phaseTransitionTriggered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stage")) {
            setStage(tag.getInt("Stage"));
        }
        phaseTransitionTriggered = tag.getBoolean("PhaseTransitionTriggered") || isStage2();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DECORATED_POT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DECORATED_POT_SHATTER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<KintsugiSerpent> move = new AnimationController<>(this, "move", 4, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(SHATTER_DEATH);
            }
            if (state.isMoving() || getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                return state.setAndContinue(SLITHER);
            }
            return state.setAndContinue(COILED_IDLE);
        });
        move.setParticleKeyframeHandler(e -> ClientFxBridge.onParticleKeyframe(this, e.getKeyframeData().getEffect(), e.getKeyframeData().getLocator()));
        controllers.add(move);

        AnimationController<KintsugiSerpent> action = new AnimationController<>(this, "action", 2, state -> {
            if (isDeadOrDying()) {
                return PlayState.STOP;
            }
            return switch (activeAttack()) {
                case ATK_STRIKE_LUNGE -> state.setAndContinue(STRIKE_LUNGE);
                case ATK_HOOD_FLARE_ROAR -> state.setAndContinue(HOOD_FLARE_ROAR);
                case ATK_KILN_BREATH -> state.setAndContinue(KILN_BREATH);
                case ATK_COIL_CRUSH -> state.setAndContinue(COIL_CRUSH);
                case ATK_SHARD_BARRAGE -> state.setAndContinue(SHARD_BARRAGE);
                case ATK_BURROW_SUBMERGE -> state.setAndContinue(BURROW_SUBMERGE);
                case ATK_BURROW_EMERGE -> state.setAndContinue(BURROW_EMERGE);
                case ATK_PHASE_TRANSITION -> state.setAndContinue(PHASE_TRANSITION);
                case ATK_KINTSUGI_NOVA -> isStage2() ? state.setAndContinue(KINTSUGI_NOVA) : PlayState.STOP;
                case ATK_FRENZIED_FLURRY -> isStage2() ? state.setAndContinue(FRENZIED_FLURRY) : PlayState.STOP;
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

    private Vec3 horizontalLook() {
        Vec3 look = new Vec3(getLookAngle().x, 0.0, getLookAngle().z);
        return look.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
    }

    private void spawnKilnShard(ServerLevel server, Vec3 origin, Vec3 velocity) {
        Optional<EntityType<?>> opt = BuiltInRegistries.ENTITY_TYPE.getOptional(KILN_SHARD_ID);
        if (opt.isEmpty()) {
            return;
        }
        Entity created = opt.get().create(server);
        if (created instanceof KintsugiKilnShard shard) {
            shard.moveTo(origin.x, origin.y, origin.z);
            shard.configure(this, velocity, KintsugiKilnShard.DEFAULT_DURATION);
            server.addFreshEntity(shard);
        }
    }

    private void spawnRadialShards(ServerLevel server, int count, double speed) {
        Vec3 origin = new Vec3(getX(), getY() + 3.8, getZ());
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0 * i) / count;
            Vec3 dir = new Vec3(Math.cos(angle), -0.3, Math.sin(angle)).normalize();
            spawnKilnShard(server, origin.add(dir.scale(1.5)), dir.scale(speed));
        }
    }

    private KintsugiMoltenBeam spawnMoltenBeam(ServerLevel server, LivingEntity target, int durationTicks) {
        Optional<EntityType<?>> opt = BuiltInRegistries.ENTITY_TYPE.getOptional(MOLTEN_BEAM_ID);
        if (opt.isEmpty()) {
            return null;
        }
        Entity created = opt.get().create(server);
        if (created instanceof KintsugiMoltenBeam beam) {
            Vec3 origin = KintsugiMoltenBeam.anchorFor(this);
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

    private class SerpentChaseGoal extends Goal {
        SerpentChaseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && activeAttack() == ATK_NONE;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0f, 30.0f);
            getNavigation().moveTo(target, isStage2() ? 1.15 : 1.0);
        }
    }

    private class SerpentAttackGoal extends Goal {
        private int tick;
        private int duration;

        SerpentAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && attackCooldown <= 0 && activeAttack() == ATK_NONE && distanceTo(target) <= 26.0;
        }

        @Override
        public boolean canContinueToUse() {
            int atk = activeAttack();
            return tick < duration && atk != ATK_NONE && atk != ATK_PHASE_TRANSITION;
        }

        @Override
        public void start() {
            getNavigation().stop();
            LivingEntity target = getTarget();
            double dist = target == null ? 6.0 : distanceTo(target);
            float roll = random.nextFloat();
            int atk;

            if (isStage2()) {
                if (dist > 10.0) {
                    if (roll < 0.32f) {
                        atk = ATK_KILN_BREATH;
                        duration = KILN_BREATH_MAX_TICKS;
                    } else if (roll < 0.62f) {
                        atk = ATK_SHARD_BARRAGE;
                        duration = 48;
                    } else if (roll < 0.82f || dist > 12.0) {
                        atk = ATK_BURROW_SUBMERGE;
                        duration = 40;
                    } else {
                        atk = ATK_KINTSUGI_NOVA;
                        duration = 56;
                    }
                } else {
                    if (roll < 0.22f) {
                        atk = ATK_FRENZIED_FLURRY;
                        duration = 52;
                    } else if (roll < 0.42f) {
                        atk = ATK_KINTSUGI_NOVA;
                        duration = 56;
                    } else if (roll < 0.56f) {
                        atk = ATK_STRIKE_LUNGE;
                        duration = 30;
                    } else if (roll < 0.70f) {
                        atk = ATK_COIL_CRUSH;
                        duration = 40;
                    } else if (roll < 0.82f) {
                        atk = ATK_KILN_BREATH;
                        duration = KILN_BREATH_MAX_TICKS;
                    } else if (roll < 0.92f) {
                        atk = ATK_SHARD_BARRAGE;
                        duration = 48;
                    } else {
                        atk = ATK_HOOD_FLARE_ROAR;
                        duration = 44;
                    }
                }
            } else {
                if (dist > 10.0) {
                    if (roll < 0.38f) {
                        atk = ATK_KILN_BREATH;
                        duration = KILN_BREATH_MAX_TICKS;
                    } else if (roll < 0.74f) {
                        atk = ATK_SHARD_BARRAGE;
                        duration = 48;
                    } else {
                        atk = ATK_BURROW_SUBMERGE;
                        duration = 40;
                    }
                } else {
                    if (roll < 0.25f) {
                        atk = ATK_STRIKE_LUNGE;
                        duration = 30;
                    } else if (roll < 0.48f) {
                        atk = ATK_COIL_CRUSH;
                        duration = 40;
                    } else if (roll < 0.64f) {
                        atk = ATK_HOOD_FLARE_ROAR;
                        duration = 44;
                    } else if (roll < 0.80f) {
                        atk = ATK_SHARD_BARRAGE;
                        duration = 48;
                    } else if (roll < 0.92f) {
                        atk = ATK_KILN_BREATH;
                        duration = KILN_BREATH_MAX_TICKS;
                    } else {
                        atk = ATK_BURROW_SUBMERGE;
                        duration = 40;
                    }
                }
            }

            tick = 0;
            triggerAttack(atk);
        }

        @Override
        public void stop() {
            endActiveBeam();
            if (activeAttack() != ATK_PHASE_TRANSITION) {
                triggerAttack(ATK_NONE);
            }
            attackCooldown = isStage2() ? (18 + random.nextInt(14)) : (26 + random.nextInt(18));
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
            boolean aiming = switch (atk) {
                case ATK_STRIKE_LUNGE -> tick <= 7;
                case ATK_FRENZIED_FLURRY -> tick <= 5 || tick >= 11 && tick <= 13;
                case ATK_KILN_BREATH, ATK_SHARD_BARRAGE -> true;
                default -> tick < 16;
            };
            if (target != null && aiming) {
                float speed = atk == ATK_KILN_BREATH ? 10.0f : 30.0f;
                getLookControl().setLookAt(target, speed, 30.0f);
            }
            if (!(level() instanceof ServerLevel server)) {
                return;
            }

            switch (atk) {
                case ATK_STRIKE_LUNGE -> {
                    if (tick == 12) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5f, 0.7f);
                        Vec3 look = horizontalLook();
                        Vec3 center = position().add(look.x * 3.5, 0.0, look.z * 3.5);
                        AABB box = new AABB(center, center).inflate(3.8, 3.0, 3.8);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, KintsugiSerpent.this::strikes)) {
                            e.hurt(damageSources().mobAttack(KintsugiSerpent.this), 15.0f);
                            e.igniteForTicks(60);
                            e.push(look.x * 1.1, 0.3, look.z * 1.1);
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_HOOD_FLARE_ROAR -> {
                    if (tick == 13) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.6f, 0.85f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.5f, 0.75f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.5), KintsugiSerpent.this::strikes)) {
                            e.hurt(damageSources().indirectMagic(KintsugiSerpent.this, KintsugiSerpent.this), 9.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.3, 0.35, push.z * 1.3);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_KILN_BREATH -> {
                    if (tick == 4) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.6f, 0.6f);
                        activeBeam = spawnMoltenBeam(server, target, KILN_BREATH_MAX_TICKS - 8);
                    }
                    if (activeBeam != null && activeBeam.isAlive() && target != null) {
                        Vec3 dir = target.getEyePosition().subtract(KintsugiMoltenBeam.anchorFor(KintsugiSerpent.this));
                        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0f;
                        float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * Mth.RAD_TO_DEG);
                        activeBeam.aimAt(yaw, pitch);
                    } else if (activeBeam == null && tick >= 12 && tick <= KILN_BREATH_MAX_TICKS - 4 && tick % 4 == 0) {
                        Vec3 origin = KintsugiMoltenBeam.anchorFor(KintsugiSerpent.this);
                        Vec3 dir = target != null ? target.getEyePosition().subtract(origin).normalize() : getLookAngle().normalize();
                        double range = 22.0;
                        AABB beamBox = new AABB(origin, origin.add(dir.scale(range))).inflate(2.0);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, beamBox, KintsugiSerpent.this::strikes)) {
                            Vec3 toEntity = e.getBoundingBox().getCenter().subtract(origin);
                            double proj = toEntity.dot(dir);
                            if (proj > 0.0 && proj <= range && origin.add(dir.scale(proj)).distanceToSqr(e.getBoundingBox().getCenter()) <= 3.24) {
                                e.hurt(damageSources().mobAttack(KintsugiSerpent.this), 6.0f);
                                e.igniteForTicks(60);
                            }
                        }
                    }
                    if (tick >= KILN_BREATH_MAX_TICKS) {
                        endActiveBeam();
                    }
                }
                case ATK_COIL_CRUSH -> {
                    if (tick == 15) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.65f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.4f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0), KintsugiSerpent.this::strikes)) {
                            e.hurt(damageSources().mobAttack(KintsugiSerpent.this), 16.0f);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.4, 0.6, push.z * 1.4);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                            e.hurtMarked = true;
                        }
                    }
                }
                case ATK_SHARD_BARRAGE -> {
                    if (tick == 17 || tick == 23 || tick == 29) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.3f, 1.15f);
                        Vec3 origin = new Vec3(getX(), getY() + 4.2, getZ());
                        Vec3 baseDir = target != null ? target.getEyePosition().subtract(origin) : getLookAngle();
                        if (baseDir.lengthSqr() < 1e-4) {
                            baseDir = new Vec3(0.0, 0.0, 1.0);
                        }
                        baseDir = baseDir.normalize();
                        int count = isStage2() ? 5 : 3;
                        float spreadDeg = isStage2() ? 14.0f : 16.0f;
                        int half = count / 2;
                        for (int i = -half; i <= half; i++) {
                            Vec3 dir = baseDir.yRot(i * spreadDeg * Mth.DEG_TO_RAD);
                            spawnKilnShard(server, origin.add(dir.scale(1.6)), dir.scale(0.95));
                        }
                    }
                }
                case ATK_BURROW_SUBMERGE -> {
                    if (tick == 9) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.8f, 0.55f);
                    }
                    if (tick >= 39) {
                        if (target != null && target.isAlive()) {
                            double angle = random.nextDouble() * Math.PI * 2.0;
                            double dist = 4.5 + random.nextDouble() * 2.5;
                            double tx = target.getX() + Math.cos(angle) * dist;
                            double tz = target.getZ() + Math.sin(angle) * dist;
                            BlockPos pos = BlockPos.containing(tx, target.getY(), tz);
                            if (server.getBlockState(pos).isAir()) {
                                teleportTo(tx, target.getY(), tz);
                            }
                        }
                        tick = 0;
                        duration = 36;
                        triggerAttack(ATK_BURROW_EMERGE);
                    }
                }
                case ATK_BURROW_EMERGE -> {
                    if (tick == 5) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.7f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5), KintsugiSerpent.this::strikes)) {
                            e.hurt(damageSources().mobAttack(KintsugiSerpent.this), 14.0f);
                            e.igniteForTicks(60);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.3, 0.65, push.z * 1.3);
                            e.hurtMarked = true;
                        }
                    }
                    if (tick == 17) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.4f, 0.9f);
                    }
                }
                case ATK_KINTSUGI_NOVA -> {
                    if (tick == 6) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6f, 0.75f);
                    }
                    if (tick == 19) {
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.0f, 0.55f);
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.HOSTILE, 1.8f, 0.65f);
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10.5), KintsugiSerpent.this::strikes)) {
                            e.hurt(damageSources().indirectMagic(KintsugiSerpent.this, KintsugiSerpent.this), 18.0f);
                            e.igniteForTicks(100);
                            Vec3 diff = e.position().subtract(position());
                            Vec3 push = diff.horizontalDistanceSqr() > 1e-4 ? new Vec3(diff.x, 0.0, diff.z).normalize() : Vec3.ZERO;
                            e.push(push.x * 1.8, 0.65, push.z * 1.8);
                            e.hurtMarked = true;
                        }
                        spawnRadialShards(server, 8, 0.85);
                    }
                }
                case ATK_FRENZIED_FLURRY -> {
                    if (tick == 10 || tick == 18 || tick == 28) {
                        boolean finisher = tick == 28;
                        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6f, finisher ? 0.6f : 0.85f);
                        if (finisher) {
                            server.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.4f, 0.75f);
                        }
                        Vec3 look = horizontalLook();
                        double radius = finisher ? 7.0 : 5.5;
                        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), KintsugiSerpent.this::strikes)) {
                            Vec3 diff = new Vec3(e.getX() - getX(), 0.0, e.getZ() - getZ());
                            double distSqr = diff.lengthSqr();
                            if (distSqr <= radius * radius && (finisher || distSqr < 1e-4 || diff.normalize().dot(look) > -0.15)) {
                                e.hurt(damageSources().mobAttack(KintsugiSerpent.this), finisher ? 14.0f : 10.0f);
                                e.igniteForTicks(60);
                                Vec3 push = distSqr > 1e-4 ? diff.normalize() : look;
                                e.push(push.x * (finisher ? 1.5 : 0.8), finisher ? 0.5 : 0.25, push.z * (finisher ? 1.5 : 0.8));
                                e.hurtMarked = true;
                            }
                        }
                    }
                }
            }
        }
    }
}
