package com.mervyn.beastwright.lair;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.block.HouseWheelBlock;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.registry.BWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction8;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public class Helm {

    public static final int REFRESH = 10;
    private static final TicketType<UUID> CREW = TicketType.create(Constants.MOD_ID + ":crew", Comparator.<UUID>naturalOrder(), REFRESH * 4);
    // Four chunks each way, which is all the map on the table shows
    private static final int CREW_CHUNKS = 5;

    public static void tick(ServerLevel rooms) {
        boolean refresh = rooms.getGameTime() % REFRESH == 0;
        TamedBosses bosses = TamedBosses.get(rooms.getServer());
        Set<UUID> occupied = new HashSet<>();
        for (ServerPlayer player : rooms.players()) {
            UUID id = bosses.tenant(Interiors.roomAt(player.blockPosition()));
            if (id != null) {
                occupied.add(id);
            }
        }
        for (UUID id : occupied) {
            TamedBosses.Boss boss = bosses.boss(id);
            ServerLevel outside = rooms.getServer().getLevel(boss.level());
            LairKeeper keeper = boss.stored() ? null : TamedBosses.find(id, rooms.getServer());
            if (keeper != null) {
                keeper.crewed();
                outside = (ServerLevel) keeper.level();
            }
            if (outside != null && !boss.stored()) {
                keepAwake(outside, id, keeper == null ? BlockPos.containing(boss.pos()) : keeper.blockPosition(), refresh);
            }
            if (refresh) {
                showCourse(rooms, boss, keeper == null ? Course.STILL : keeper.course());
            }
        }
    }

    public static void keepAwake(ServerLevel outside, UUID id, BlockPos at, boolean refresh) {
        if (!BWConfig.get().tamedBossesTravel()) {
            return;
        }
        outside.resetEmptyTime();
        if (refresh) {
            outside.getChunkSource().addRegionTicket(CREW, new ChunkPos(at), CREW_CHUNKS, id);
        }
    }

    private static void showCourse(ServerLevel rooms, TamedBosses.Boss boss, Course course) {
        Interiors.find(rooms, boss, BWBlocks.HOUSE_WHEEL.get()).ifPresent(wheel -> {
            BlockState state = rooms.getBlockState(wheel.pos());
            if (state.is(BWBlocks.HOUSE_WHEEL.get()) && state.getValue(HouseWheelBlock.MODE) != course) {
                rooms.setBlockAndUpdate(wheel.pos(), state.setValue(HouseWheelBlock.MODE, course));
            }
        });
    }

    @Nullable
    public static LairKeeper keeper(ServerLevel rooms, BlockPos pos) {
        TamedBosses bosses = TamedBosses.get(rooms.getServer());
        UUID id = rooms.dimension().equals(Interiors.LEVEL) ? bosses.tenant(Interiors.roomAt(pos)) : null;
        if (id == null || bosses.boss(id).stored()) {
            return null;
        }
        LairKeeper keeper = TamedBosses.find(id, rooms.getServer());
        return keeper != null && keeper.isAlive() ? keeper : null;
    }

    public static void use(ServerPlayer player, BlockPos wheel, int turn) {
        LairKeeper keeper = keeper(player.serverLevel(), wheel);
        if (keeper == null) {
            say(player, "not_out");
            return;
        }
        if (turn == 0) {
            steer(player, keeper, keeper.course().next(), 0);
        } else {
            steer(player, keeper, keeper.course(), turn);
        }
        player.level().playSound(null, wheel, SoundEvents.WOODEN_TRAPDOOR_OPEN, player.getSoundSource(), 0.6f, 1.4f);
        showCourse(player.serverLevel(), TamedBosses.get(player.server).boss(keeper.getUUID()), keeper.course());
    }

    public static void steer(ServerPlayer player, LairKeeper keeper, Course course, int turn) {
        if (!player.getUUID().equals(keeper.getOwnerUUID())) {
            say(player, "not_yours");
            return;
        }
        if (!BWConfig.get().tamedBossesTravel()) {
            say(player, "off");
            return;
        }
        Direction8[] all = Direction8.values();
        keeper.setHeading(all[Math.floorMod(keeper.heading().ordinal() + turn, all.length)]);
        if (course != keeper.course()) {
            keeper.setCourse(course);
        }
        player.displayClientMessage(status(keeper), true);
    }

    static void stepOut(ServerPlayer player, LairKeeper keeper) {
        if (!keeper.isVehicle() && inside(keeper).allMatch(player::equals)) {
            keeper.setCourse(Course.STILL);
        }
    }

    private static Stream<ServerPlayer> inside(LairKeeper keeper) {
        ServerLevel rooms = keeper.getServer().getLevel(Interiors.LEVEL);
        TamedBosses bosses = TamedBosses.get(keeper.getServer());
        return rooms == null ? Stream.empty() : rooms.players().stream().filter(p -> keeper.getUUID().equals(bosses.tenant(Interiors.roomAt(p.blockPosition()))));
    }

    private static Component status(LairKeeper keeper) {
        BlockPos at = keeper.blockPosition();
        Component heading = Component.translatable("message.beastwright.helm.heading." + keeper.heading().name().toLowerCase(Locale.ROOT));
        return Component.translatable("message.beastwright.helm." + keeper.course().getSerializedName(), heading, at.getX(), at.getY(), at.getZ());
    }

    public static void stuck(LairKeeper keeper) {
        BlockPos at = keeper.blockPosition();
        Component message = Component.translatable("message.beastwright.helm.stuck", keeper.getName(), at.getX(), at.getY(), at.getZ());
        inside(keeper).forEach(p -> p.sendSystemMessage(message));
        if (keeper.getFirstPassenger() instanceof ServerPlayer lookout) {
            lookout.sendSystemMessage(message);
        }
    }

    public static void lookOut(ServerPlayer player, BlockPos spyglass) {
        LairKeeper keeper = keeper(player.serverLevel(), spyglass);
        if (keeper == null) {
            say(player, "not_out");
        } else if (keeper.isVehicle()) {
            say(player, "lookout_taken");
        } else {
            Interiors.climb(player, keeper);
        }
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.beastwright.helm." + key), true);
    }
}
