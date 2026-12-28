package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.item.BoundBoss;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWItems;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class Interiors {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "interiors"));

    private static final int SPACING = 1024;
    private static final int FLOOR = 96;
    private static final float[] TURNS = {0.0f, 45.0f, -45.0f, 90.0f, -90.0f, 135.0f, -135.0f, 180.0f};
    private static final int[] STEPS = {0, 1, -1, 2, -2, 3, -3};
    private static final int DROP = 12;
    private static final double DISMOUNT_RANGE = 24.0;
    private static final int BREATHING_TICKS = 200;

    public static BlockPos origin(int room) {
        return new BlockPos(room * SPACING, FLOOR, 0);
    }

    public static int roomAt(BlockPos pos) {
        return Math.floorDiv(pos.getX() + SPACING / 2, SPACING);
    }

    public static void enter(ServerPlayer player, LairKeeper keeper) {
        ServerLevel level = player.level().getServer().getLevel(LEVEL);
        TamedBosses bosses = TamedBosses.get(player.level().getServer());
        if (level == null || !welcomes(player, keeper)) {
            return;
        }
        bosses.seen(keeper);
        TamedBosses.Boss boss = bosses.boss(keeper.getUUID());
        boolean owner = player.getUUID().equals(boss.owner());
        boolean first = boss.room() == TamedBosses.NO_ROOM;
        BlockPos at = origin(bosses.moveIn(boss));
        if (first) {
            // The house can reach the disk minutes before this does, and a crash in between gives its room to another boss
            player.level().getServer().overworld().getDataStorage().saveAndJoin();
        }
        StructureTemplate house = house(level, boss);
        if (level.getBlockState(at.offset(house.getSize().getX() / 2, 0, house.getSize().getZ() / 2)).isAir()) {
            StructurePlaceSettings settings = new StructurePlaceSettings().addProcessor(new PaletteSwapProcessor("pantry"));
            house.placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
        }
        creak(player);
        Helm.keepAwake((ServerLevel) keeper.level(), keeper.blockPosition(), true);
        sendInside(player, level, boss);
        if (first && owner) {
            say(player, "hint");
        }
    }

    public static boolean welcomes(ServerPlayer player, LairKeeper keeper) {
        TamedBosses.Boss boss = TamedBosses.get(player.level().getServer()).boss(keeper.getUUID());
        if (boss != null && !boss.open() && !player.getUUID().equals(boss.owner())) {
            say(player, "locked");
            return false;
        }
        return boss != null;
    }

    private static StructureTemplate house(ServerLevel level, TamedBosses.Boss boss) {
        return level.getStructureManager().getOrCreate(boss.type().withPrefix("interior/"));
    }

    private static void sendInside(ServerPlayer player, ServerLevel level, TamedBosses.Boss boss) {
        sendBeside(player, level, find(level, boss, BWBlocks.HOUSE_DOOR.get()).orElseThrow(), false);
    }

    private static void sendBeside(ServerPlayer player, ServerLevel level, StructureTemplate.StructureBlockInfo block, boolean faceIt) {
        Direction facing = block.state().getValue(HorizontalDirectionalBlock.FACING);
        Direction look = faceIt ? facing.getOpposite() : facing;
        send(player, new TeleportTransition(level, Vec3.atBottomCenterOf(block.pos().relative(facing)), Vec3.ZERO, look.toYRot(), 0.0f, TeleportTransition.DO_NOTHING));
    }

    static Optional<StructureTemplate.StructureBlockInfo> find(ServerLevel level, TamedBosses.Boss boss, Block block) {
        return house(level, boss).filterBlocks(origin(boss.room()), new StructurePlaceSettings(), block).stream()
                .min(Comparator.comparingInt(b -> b.pos().getY()));
    }

    static void climb(ServerPlayer player, LairKeeper keeper) {
        send(player, new TeleportTransition((ServerLevel) keeper.level(), keeper.position().add(keeper.lookout()), Vec3.ZERO, keeper.yBodyRot, 0.0f, TeleportTransition.DO_NOTHING));
        player.startRiding(keeper, true, true);
    }

    public static void climbDown(ServerPlayer player, LairKeeper keeper) {
        player.removeEffect(MobEffects.SLOW_FALLING);
        ServerLevel rooms = player.level().getServer().getLevel(LEVEL);
        TamedBosses.Boss boss = TamedBosses.get(player.level().getServer()).boss(keeper.getUUID());
        if (rooms == null || boss == null || boss.room() == TamedBosses.NO_ROOM || player.isRemoved() || !player.isAlive() || player.isPassenger()
                || player.level() != keeper.level() || !player.closerThan(keeper, DISMOUNT_RANGE)) {
            return;
        }
        find(rooms, boss, BWBlocks.HOUSE_SPYGLASS.get()).ifPresentOrElse(spyglass -> sendBeside(player, rooms, spyglass, true), () -> sendInside(player, rooms, boss));
    }

    public static void leave(ServerPlayer player, BlockPos door) {
        MinecraftServer server = player.level().getServer();
        TamedBosses bosses = TamedBosses.get(server);
        UUID id = bosses.tenant(roomAt(door));
        if (id == null) {
            sendToSpawn(player);
            return;
        }
        TamedBosses.Boss boss = bosses.boss(id);
        ServerPlayer holder = boss.stored() ? holder(server, id, boss.generation()) : null;
        if (holder != null && arrive(player, holder.level(), holder.position(), holder.getYRot(), 1.5)) {
            return;
        }
        LairKeeper keeper = TamedBosses.find(id, server);
        if (keeper != null) {
            Helm.stepOut(player, keeper);
            bosses.seen(keeper);
        }
        ServerLevel level = server.getLevel(boss.level());
        if (level == null || !arrive(player, level, boss.pos(), boss.yRot(), boss.exit())) {
            sendToSpawn(player);
        }
    }

    public static void toggleOpen(ServerPlayer player, BlockPos door) {
        TamedBosses bosses = TamedBosses.get(player.level().getServer());
        UUID id = bosses.tenant(roomAt(door));
        if (id == null || !player.getUUID().equals(bosses.boss(id).owner())) {
            return;
        }
        say(player, bosses.toggleOpen(id) ? "open" : "closed");
    }

    @Nullable
    private static ServerPlayer holder(MinecraftServer server, UUID id, int generation) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.level().dimension().equals(LEVEL) && player.getInventory().contains(stack -> {
                BoundBoss bound = stack.get(BWItems.BOUND_BOSS.get());
                return bound != null && bound.boss().equals(id) && bound.generation() == generation;
            })) {
                return player;
            }
        }
        return null;
    }

    private static boolean arrive(ServerPlayer player, ServerLevel level, Vec3 beside, float yRot, double distance) {
        for (float turn : TURNS) {
            Vec3 side = beside.add(Vec3.directionFromRotation(0.0f, yRot + turn).scale(distance));
            for (int dy : STEPS) {
                if (stand(player, level, BlockPos.containing(side.x, side.y + dy, side.z), yRot + turn)) {
                    return true;
                }
            }
        }
        Vec3 nearest = null;
        float facing = yRot;
        for (float turn : TURNS) {
            Vec3 at = below(level, BlockPos.containing(beside.add(Vec3.directionFromRotation(0.0f, yRot + turn).scale(distance))));
            if (at != null && (nearest == null || at.y > nearest.y)) {
                nearest = at;
                facing = yRot + turn;
            }
        }
        if (nearest == null) {
            nearest = below(level, BlockPos.containing(beside));
        }
        if (nearest == null && !level.dimensionType().hasCeiling()) {
            nearest = below(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(beside)));
        }
        if (nearest == null) {
            return false;
        }
        put(player, level, nearest, facing);
        return true;
    }

    @Nullable
    private static Vec3 below(ServerLevel level, BlockPos from) {
        for (int dy = 0; dy <= DROP; dy++) {
            BlockPos pos = from.below(dy);
            Vec3 floor = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, pos, true);
            if (floor != null) {
                return floor;
            }
            Vec3 at = Vec3.atBottomCenterOf(pos);
            AABB body = EntityTypes.PLAYER.getDimensions().makeBoundingBox(at);
            if (level.getFluidState(pos).is(FluidTags.WATER) && level.noBlockCollision(null, body) && level.getWorldBorder().isWithinBounds(body)) {
                return at;
            }
            if (!DismountHelper.nonClimbableShape(level, pos).isEmpty() || level.getFluidState(pos).is(FluidTags.LAVA)) {
                return null;
            }
        }
        return null;
    }

    private static boolean stand(ServerPlayer player, ServerLevel level, BlockPos pos, float yRot) {
        Vec3 at = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, pos, true);
        if (at == null) {
            return false;
        }
        put(player, level, at, yRot);
        return true;
    }

    private static void put(ServerPlayer player, ServerLevel level, Vec3 at, float yRot) {
        send(player, new TeleportTransition(level, at, Vec3.ZERO, Mth.wrapDegrees(yRot), 0.0f, TeleportTransition.DO_NOTHING));
        if (level.getFluidState(BlockPos.containing(player.getEyePosition())).is(FluidTags.WATER)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, BREATHING_TICKS, 0, false, false, true));
        }
    }

    private static void sendToSpawn(ServerPlayer player) {
        send(player, TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING));
    }

    private static void send(ServerPlayer player, TeleportTransition to) {
        player.stopRiding();
        // The player still remembers the block they stood on in this world, and would load it in the other one
        player.setOnGround(false);
        player.teleport(to);
        player.resetFallDistance();
        player.setAirSupply(player.getMaxAirSupply());
        creak(player);
    }

    private static void creak(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.9f);
    }

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("message.beastwright.house." + key));
    }

    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(LEVEL) || level.players().isEmpty()) {
            return;
        }
        Helm.tick(level);
        ServerLevel outside = level.getServer().overworld();
        openBorder(level);
        sleep(level, outside);
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.tickCount % 20 == 0) {
                fetch(player, level);
            }
        }
    }

    // Chorus fruit can put a player on the roof, with the only door inside
    private static void fetch(ServerPlayer player, ServerLevel level) {
        if (player.isSpectator() || player.getAbilities().flying || !level.hasChunkAt(player.blockPosition())
                || level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ()) > player.getBlockY()) {
            return;
        }
        TamedBosses bosses = TamedBosses.get(player.level().getServer());
        UUID id = bosses.tenant(roomAt(player.blockPosition()));
        if (id == null) {
            sendToSpawn(player);
        } else {
            sendInside(player, level, bosses.boss(id));
        }
    }

    // A border set by someone standing in here would cut off most plots
    private static void openBorder(ServerLevel level) {
        WorldBorder border = level.getWorldBorder();
        if (border.getSize() < WorldBorder.MAX_SIZE) {
            border.setCenter(0.0, 0.0);
            border.setSize(WorldBorder.MAX_SIZE);
        }
    }

    // Vanilla lets a sleeping dimension skip the night without asking the overworld, so the sleepers here are woken before it looks
    private static void sleep(ServerLevel level, ServerLevel outside) {
        if (level.players().stream().noneMatch(Player::isSleepingLongEnough)) {
            return;
        }
        long asleep = level.players().stream().filter(Player::isSleepingLongEnough).count()
                + outside.players().stream().filter(Player::isSleeping).count();
        long awake = level.players().stream().filter(p -> !p.isSpectator() && !p.isSleepingLongEnough()).count()
                + outside.players().stream().filter(p -> !p.isSpectator() && !p.isSleeping()).count();
        int percentage = level.getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
        if (asleep < Math.max(1, Mth.ceil((asleep + awake) * percentage / 100.0f))) {
            level.players().stream().filter(Player::isSleepingLongEnough).forEach(p -> say(p, "others_awake"));
            SleepStatus here = new SleepStatus();
            here.update(level.players());
            if (here.areEnoughDeepSleeping(percentage, level.players())) {
                wake(level);
            }
            return;
        }
        if (level.getGameRules().get(GameRules.ADVANCE_TIME)) {
            outside.dimensionType().defaultClock().ifPresent(clock -> outside.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP));
        }
        wake(level);
        if (level.getGameRules().get(GameRules.ADVANCE_WEATHER) && outside.isRaining()) {
            outside.resetWeatherCycle();
        }
    }

    private static void wake(ServerLevel level) {
        List.copyOf(level.players()).stream().filter(Player::isSleeping).forEach(p -> p.stopSleepInBed(false, false));
    }
}
