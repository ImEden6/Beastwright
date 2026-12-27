package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.item.BoundBoss;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.worldgen.PaletteSwapProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class Interiors {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Constants.MOD_ID, "interiors"));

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
        ServerLevel level = player.server.getLevel(LEVEL);
        TamedBosses bosses = TamedBosses.get(player.server);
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
            player.server.overworld().getDataStorage().save();
        }
        StructureTemplate house = house(level, boss);
        if (level.getBlockState(at.offset(house.getSize().getX() / 2, 0, house.getSize().getZ() / 2)).isAir()) {
            StructurePlaceSettings settings = new StructurePlaceSettings().addProcessor(new PaletteSwapProcessor("pantry"));
            house.placeInWorld(level, at, at, settings, level.random, Block.UPDATE_CLIENTS);
        }
        creak(player);
        Helm.keepAwake((ServerLevel) keeper.level(), keeper.getUUID(), keeper.blockPosition(), true);
        sendInside(player, level, boss);
        if (first && owner) {
            say(player, "hint");
        }
    }

    public static boolean welcomes(ServerPlayer player, LairKeeper keeper) {
        TamedBosses.Boss boss = TamedBosses.get(player.server).boss(keeper.getUUID());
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
        send(player, level, Vec3.atBottomCenterOf(block.pos().relative(facing)), look.toYRot());
    }

    static Optional<StructureTemplate.StructureBlockInfo> find(ServerLevel level, TamedBosses.Boss boss, Block block) {
        return house(level, boss).filterBlocks(origin(boss.room()), new StructurePlaceSettings(), block).stream()
                .min(Comparator.comparingInt(b -> b.pos().getY()));
    }

    static void climb(ServerPlayer player, LairKeeper keeper) {
        send(player, (ServerLevel) keeper.level(), keeper.position().add(keeper.lookout()), keeper.yBodyRot);
        player.startRiding(keeper, true);
    }

    public static void climbDown(ServerPlayer player, LairKeeper keeper) {
        player.removeEffect(MobEffects.SLOW_FALLING);
        ServerLevel rooms = player.server.getLevel(LEVEL);
        TamedBosses.Boss boss = TamedBosses.get(player.server).boss(keeper.getUUID());
        if (rooms == null || boss == null || boss.room() == TamedBosses.NO_ROOM || player.isRemoved() || !player.isAlive() || player.isPassenger()
                || player.level() != keeper.level() || !player.closerThan(keeper, DISMOUNT_RANGE)) {
            return;
        }
        find(rooms, boss, BWBlocks.HOUSE_SPYGLASS.get()).ifPresentOrElse(spyglass -> sendBeside(player, rooms, spyglass, true), () -> sendInside(player, rooms, boss));
    }

    public static void leave(ServerPlayer player, BlockPos door) {
        MinecraftServer server = player.server;
        TamedBosses bosses = TamedBosses.get(server);
        UUID id = bosses.tenant(roomAt(door));
        if (id == null) {
            sendToSpawn(player);
            return;
        }
        TamedBosses.Boss boss = bosses.boss(id);
        ServerPlayer holder = boss.stored() ? holder(server, id, boss.generation()) : null;
        if (holder != null && arrive(player, holder.serverLevel(), holder.position(), holder.getYRot(), 1.5)) {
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
        TamedBosses bosses = TamedBosses.get(player.server);
        UUID id = bosses.tenant(roomAt(door));
        if (id == null || !player.getUUID().equals(bosses.boss(id).owner())) {
            return;
        }
        say(player, bosses.toggleOpen(id) ? "open" : "closed");
    }

    @Nullable
    private static ServerPlayer holder(MinecraftServer server, UUID id, int generation) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.level().dimension().equals(LEVEL) && player.getInventory().hasAnyMatching(stack -> {
                BoundBoss bound = BoundBoss.on(stack);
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
            Vec3 floor = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true);
            if (floor != null) {
                return floor;
            }
            Vec3 at = Vec3.atBottomCenterOf(pos);
            AABB body = EntityType.PLAYER.getDimensions().makeBoundingBox(at);
            if (level.getFluidState(pos).is(FluidTags.WATER) && !level.getBlockCollisions(null, body).iterator().hasNext() && level.getWorldBorder().isWithinBounds(body)) {
                return at;
            }
            if (!DismountHelper.nonClimbableShape(level, pos).isEmpty() || level.getFluidState(pos).is(FluidTags.LAVA)) {
                return null;
            }
        }
        return null;
    }

    private static boolean stand(ServerPlayer player, ServerLevel level, BlockPos pos, float yRot) {
        Vec3 at = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true);
        if (at == null) {
            return false;
        }
        put(player, level, at, yRot);
        return true;
    }

    private static void put(ServerPlayer player, ServerLevel level, Vec3 at, float yRot) {
        send(player, level, at, Mth.wrapDegrees(yRot));
        if (level.getFluidState(BlockPos.containing(player.getEyePosition())).is(FluidTags.WATER)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, BREATHING_TICKS, 0, false, false, true));
        }
    }

    private static void sendToSpawn(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos safe = PlayerRespawnLogic.getSpawnPosInChunk(level, new ChunkPos(spawn));
        send(player, level, Vec3.atBottomCenterOf(safe != null ? safe : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn)), 0.0f);
    }

    private static void send(ServerPlayer player, ServerLevel level, Vec3 to, float yRot) {
        player.teleportTo(level, to.x, to.y, to.z, Set.of(), yRot, 0.0f);
        // The player still remembers the block they stood on in the other world, and would load it in this one
        player.setOnGround(false);
        // Changing dimension this way gives the client a new player without its abilities, effects or bars
        player.onUpdateAbilities();
        player.getActiveEffects().forEach(effect -> player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect)));
        player.resetSentInfo();
        player.setExperienceLevels(player.experienceLevel);
        player.resetFallDistance();
        player.setAirSupply(player.getMaxAirSupply());
        creak(player);
    }

    private static void creak(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.9f);
    }

    private static void say(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.beastwright.house." + key), true);
    }

    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(LEVEL) || level.players().isEmpty()) {
            return;
        }
        Helm.tick(level);
        ServerLevel outside = level.getServer().overworld();
        openBorder(level, outside);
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
        TamedBosses bosses = TamedBosses.get(player.server);
        UUID id = bosses.tenant(roomAt(player.blockPosition()));
        if (id == null) {
            sendToSpawn(player);
        } else {
            sendInside(player, level, bosses.boss(id));
        }
    }

    // The overworld's border is copied onto every dimension, which would put most plots outside a small one
    private static void openBorder(ServerLevel level, ServerLevel outside) {
        double full = WorldBorder.DEFAULT_SETTINGS.getSize();
        if (level.getWorldBorder().getSize() < full) {
            level.getWorldBorder().applySettings(WorldBorder.DEFAULT_SETTINGS);
        }
        if (outside.getWorldBorder().getSize() < full) {
            for (ServerPlayer player : level.players()) {
                if (player.tickCount % 20 == 1) {
                    player.connection.send(new ClientboundInitializeBorderPacket(level.getWorldBorder()));
                }
            }
        }
    }

    // Vanilla lets a sleeping dimension skip the night only for itself, and time belongs to the overworld
    private static void sleep(ServerLevel level, ServerLevel outside) {
        if (level.players().stream().noneMatch(Player::isSleepingLongEnough)) {
            return;
        }
        long asleep = level.players().stream().filter(Player::isSleepingLongEnough).count()
                + outside.players().stream().filter(Player::isSleeping).count();
        long awake = level.players().stream().filter(p -> !p.isSpectator() && !p.isSleepingLongEnough()).count()
                + outside.players().stream().filter(p -> !p.isSpectator() && !p.isSleeping()).count();
        int percentage = level.getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
        if (asleep < Math.max(1, Mth.ceil((asleep + awake) * percentage / 100.0f))) {
            level.players().stream().filter(Player::isSleepingLongEnough).forEach(p -> say(p, "others_awake"));
            return;
        }
        if (level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            long next = outside.getDayTime() + 24000L;
            outside.setDayTime(next - next % 24000L);
        }
        if (level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE) && outside.isRaining()) {
            outside.setWeatherParameters(0, 0, false, false);
        }
    }
}
