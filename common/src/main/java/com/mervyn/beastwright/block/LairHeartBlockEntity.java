package com.mervyn.beastwright.block;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.item.BindingItem;
import com.mervyn.beastwright.lair.HeartState;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWBlockEntities;
import com.mervyn.beastwright.registry.BWBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LairHeartBlockEntity extends BlockEntity {

    public static final int RETURN_TICKS = 200;
    public static final int BUFF_INTERVAL = 40;
    public static final int BUFF_TICKS = 300;
    private static final int BUFF_REACH = 16;
    public static final String VAELITH_TAMED = "vaelith:tamed";

    private HeartState state = new HeartState();
    private final Map<UUID, Entity> tracked = new HashMap<>();

    public LairHeartBlockEntity(BlockPos pos, BlockState blockState) {
        super(BWBlockEntities.LAIR_HEART.get(), pos, blockState);
    }

    public HeartState state() {
        return state;
    }

    public void configure(List<Identifier> bosses, BoundingBox arena, BlockPos spawn) {
        state.configure(bosses, arena, spawn);
        tracked.clear();
        setChanged();
    }

    private Rotation rotation() {
        return switch (getBlockState().getValue(LairHeartBlock.FACING)) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private BoundingBox arenaBox() {
        return state.arena(rotation()).moved(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    public AABB arena() {
        return AABB.of(arenaBox());
    }

    public Vec3 home() {
        return Vec3.atBottomCenterOf(worldPosition.offset(state.spawn(rotation())));
    }

    public static void tick(Level level, BlockPos pos, BlockState blockState, LairHeartBlockEntity heart) {
        if (level instanceof ServerLevel server) {
            heart.tick(server);
        }
    }

    private void tick(ServerLevel level) {
        if (level.getGameTime() % BUFF_INTERVAL == 0) {
            buffSwimmers(level);
        }
        if (state.defeated() || state.bosses().isEmpty()) {
            return;
        }
        if (!state.spawned()) {
            if (watched(level)) {
                spawn(level);
            }
            return;
        }
        for (HeartState.Boss boss : state.bosses()) {
            if (boss.resolved() || boss.uuid() == null) {
                continue;
            }
            Entity entity = find(level, boss.uuid());
            if (entity != null && gone(entity) || TamedBosses.get(level.getServer()).boss(boss.uuid()) != null) {
                boss.resolve();
                tracked.remove(boss.uuid());
                setChanged();
            }
        }
        if (state.allResolved()) {
            defeat(level);
            return;
        }
        if (state.returning() >= 0) {
            walkHome(level);
            return;
        }
        if (anyoneInside(level)) {
            state.setAbsent(0);
        } else {
            state.setAbsent(state.absent() + 1);
            if (state.absent() >= BWConfig.get().lairResetSeconds() * SharedConstants.TICKS_PER_SECOND) {
                startReturn(level);
            }
        }
        setChanged();
    }

    private void buffSwimmers(ServerLevel level) {
        if (!level.getFluidState(BlockPos.containing(home())).is(FluidTags.WATER)) {
            return;
        }
        AABB waters = arena().inflate(BUFF_REACH);
        for (Player player : level.players()) {
            if (!player.isSpectator() && player.isAlive() && player.isInWater() && waters.contains(player.position())) {
                refresh(player, MobEffects.WATER_BREATHING);
                refresh(player, MobEffects.DOLPHINS_GRACE);
            }
        }
    }

    private static void refresh(Player player, Holder<MobEffect> effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current == null || current.endsWithin(BUFF_TICKS)) {
            player.addEffect(new MobEffectInstance(effect, BUFF_TICKS, 0, true, false, true));
        }
    }

    private boolean anyoneInside(ServerLevel level) {
        AABB arena = arena();
        for (Player player : level.players()) {
            if (!player.isSpectator() && player.isAlive() && arena.contains(player.position())) {
                return true;
            }
        }
        return false;
    }

    private boolean watched(ServerLevel level) {
        AABB arena = arena();
        Vec3 target = home().add(0, 0.5, 0);
        for (Player player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || !arena.contains(player.position())) {
                continue;
            }
            HitResult hit = level.clip(new ClipContext(player.getEyePosition(), target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private void spawn(ServerLevel level) {
        List<HeartState.Boss> waiting = state.bosses().stream().filter(b -> !b.resolved()).toList();
        Vec3 home = home();
        for (int i = 0; i < waiting.size(); i++) {
            HeartState.Boss boss = waiting.get(i);
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(boss.type());
            if (type.isEmpty()) {
                Constants.LOG.warn("lair heart at {} names unknown boss {}", worldPosition, boss.type());
                continue;
            }
            Entity entity = type.get().create(level, EntitySpawnReason.TRIGGERED);
            if (entity == null) {
                continue;
            }
            double spread = (i - (waiting.size() - 1) / 2.0) * 3.0;
            entity.snapTo(home.x + spread, home.y, home.z, level.getRandom().nextFloat() * 360.0f, 0.0f);
            if (entity instanceof Mob mob) {
                mob.setPersistenceRequired();
                tether(mob);
            }
            level.addFreshEntity(entity);
            boss.bind(entity.getUUID());
            tracked.put(entity.getUUID(), entity);
        }
        state.setSpawned(true);
        state.setAbsent(0);
        setChanged();
    }

    private void tether(Mob mob) {
        AABB arena = arena();
        BlockPos center = BlockPos.containing(arena.getCenter());
        mob.setHomeTo(center, (int) Math.ceil(Math.max(arena.getXsize(), arena.getZsize()) / 2.0));
    }

    @Nullable
    private Entity find(ServerLevel level, UUID uuid) {
        Entity entity = tracked.get(uuid);
        if (entity != null && (!entity.isRemoved() || entity.getRemovalReason() == Entity.RemovalReason.KILLED)) {
            return entity;
        }
        entity = level.getEntity(uuid);
        if (entity == null) {
            tracked.remove(uuid);
            return null;
        }
        tracked.put(uuid, entity);
        if (entity instanceof Mob mob) {
            tether(mob);
        }
        return entity;
    }

    private static boolean gone(Entity entity) {
        if (entity.entityTags().contains(BindingItem.TAMED) || entity.entityTags().contains(VAELITH_TAMED)) {
            return true;
        }
        if (entity.isRemoved() && entity.getRemovalReason() == Entity.RemovalReason.KILLED) {
            return true;
        }
        return entity instanceof LivingEntity living && living.isDeadOrDying();
    }

    private void startReturn(ServerLevel level) {
        state.setReturning(0);
        Vec3 home = home();
        for (HeartState.Boss boss : state.bosses()) {
            if (boss.resolved() || boss.uuid() == null) {
                continue;
            }
            if (find(level, boss.uuid()) instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().moveTo(home.x, home.y, home.z, 1.0);
            }
        }
        setChanged();
    }

    private void walkHome(ServerLevel level) {
        int ticks = state.returning() + 1;
        state.setReturning(ticks);
        Vec3 home = home();
        boolean waiting = false;
        for (HeartState.Boss boss : state.bosses()) {
            if (boss.resolved() || boss.uuid() == null) {
                continue;
            }
            Entity entity = find(level, boss.uuid());
            if (entity == null && ticks < RETURN_TICKS) {
                waiting = true;
                continue;
            }
            if (entity != null) {
                if (entity.position().distanceToSqr(home) > 4.0 && ticks < RETURN_TICKS) {
                    waiting = true;
                    continue;
                }
                if (entity instanceof LivingEntity living) {
                    living.setHealth(living.getMaxHealth());
                }
                entity.discard();
                tracked.remove(boss.uuid());
            }
            boss.bind(null);
        }
        if (!waiting) {
            state.setSpawned(false);
            state.setReturning(-1);
            state.setAbsent(0);
        }
        setChanged();
    }

    private void defeat(ServerLevel level) {
        state.setDefeated(true);
        state.setReturning(-1);
        tracked.clear();
        setChanged();
        BoundingBox arena = arenaBox();
        for (BlockPos pos : BlockPos.betweenClosed(arena.minX(), arena.minY(), arena.minZ(), arena.maxX(), arena.maxY(), arena.maxZ())) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState vault = level.getBlockState(pos);
            if (vault.is(BWBlocks.REWARD_VAULT.get()) && vault.getValue(RewardVaultBlock.SEALED)) {
                level.setBlock(pos, vault.setValue(RewardVaultBlock.SEALED, false), 3);
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        state = HeartState.load(input.read("lair", CompoundTag.CODEC).orElseGet(CompoundTag::new));
        tracked.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("lair", CompoundTag.CODEC, state.save());
    }
}
