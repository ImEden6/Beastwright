package com.mervyn.beastwright.block;

import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.Course;
import com.mervyn.beastwright.lair.Helm;
import com.mervyn.beastwright.lair.Interiors;
import com.mervyn.beastwright.registry.BWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class HouseMapTableBlockEntity extends BlockEntity {

    public static final int SIZE = 128;
    private static final int ARROW_EVERY = 5;
    private static final int DRAW_EVERY = 40;
    private static final double REDRAW_AFTER = 4.0;
    private static final int RIM = 120;
    private static final int ROOF_CLEARANCE = 12;
    // The game counts its own map ids up from 0
    private static final int FIRST_ID = -2;

    private Vec3 centre = Vec3.ZERO;
    private final Set<UUID> shown = new HashSet<>();

    public HouseMapTableBlockEntity(BlockPos pos, BlockState state) {
        super(BWBlockEntities.HOUSE_MAP_TABLE.get(), pos, state);
    }

    public static MapId mapAt(BlockPos pos) {
        return new MapId(FIRST_ID - Interiors.roomAt(pos));
    }

    public static void tick(Level level, BlockPos pos, BlockState state, HouseMapTableBlockEntity table) {
        if (level.getGameTime() % ARROW_EVERY == 0) {
            table.show((ServerLevel) level, pos);
        }
    }

    private void show(ServerLevel rooms, BlockPos pos) {
        List<ServerPlayer> viewers = rooms.getPlayers(p -> Interiors.roomAt(p.blockPosition()) == Interiors.roomAt(pos));
        shown.retainAll(viewers.stream().map(ServerPlayer::getUUID).toList());
        LairKeeper keeper = Helm.keeper(rooms, pos);
        if (viewers.isEmpty() || keeper == null) {
            return;
        }
        boolean fresh = viewers.stream().anyMatch(p -> !shown.contains(p.getUUID()));
        boolean drifted = rooms.getGameTime() % DRAW_EVERY == 0 && keeper.position().distanceToSqr(centre) > REDRAW_AFTER * REDRAW_AFTER;
        MapItemSavedData.MapPatch land = null;
        if (fresh || drifted) {
            centre = keeper.position();
            land = new MapItemSavedData.MapPatch(0, 0, SIZE, SIZE, draw((ServerLevel) keeper.level(), keeper.blockPosition()));
        }
        ClientboundMapItemDataPacket packet = new ClientboundMapItemDataPacket(mapAt(pos), (byte) 0, false, marks(keeper), land);
        for (ServerPlayer viewer : viewers) {
            viewer.connection.send(packet);
            shown.add(viewer.getUUID());
        }
    }

    private List<MapDecoration> marks(LairKeeper keeper) {
        List<MapDecoration> marks = new ArrayList<>();
        marks.add(mark(MapDecorationTypes.PLAYER, (keeper.getX() - centre.x) * 2.0, (keeper.getZ() - centre.z) * 2.0, keeper.yBodyRot));
        if (keeper.course() == Course.WALK) {
            marks.add(mark(MapDecorationTypes.TARGET_POINT, keeper.heading().getStepX() * RIM, keeper.heading().getStepZ() * RIM, 180.0f));
        }
        return marks;
    }

    private static MapDecoration mark(Holder<MapDecorationType> type, double x, double z, float yaw) {
        return new MapDecoration(type, (byte) Mth.clamp(x, -RIM, RIM), (byte) Mth.clamp(z, -RIM, RIM), (byte) (Math.round(yaw / 22.5f) & 15), Optional.empty());
    }

    private static byte[] draw(ServerLevel level, BlockPos centre) {
        byte[] colours = new byte[SIZE * SIZE];
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE; x++) {
            int north = Integer.MIN_VALUE;
            for (int z = -1; z < SIZE; z++) {
                at.set(centre.getX() + x - SIZE / 2, centre.getY(), centre.getZ() + z - SIZE / 2);
                LevelChunk chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
                if (chunk == null) {
                    north = Integer.MIN_VALUE;
                    continue;
                }
                MapColor colour = surface(level, chunk, at);
                int height = at.getY();
                int step = north == Integer.MIN_VALUE ? 0 : height - north;
                if (colour == MapColor.WATER) {
                    step = 1 - depth(chunk, at) / 4;
                }
                north = height;
                if (z >= 0) {
                    MapColor.Brightness light = step > 0 ? MapColor.Brightness.HIGH : step < 0 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                    colours[x + z * SIZE] = colour.getPackedId(light);
                }
            }
        }
        return colours;
    }

    private static MapColor surface(ServerLevel level, LevelChunk chunk, BlockPos.MutableBlockPos at) {
        if (level.dimensionType().hasCeiling()) {
            at.move(0, ROOF_CLEARANCE, 0);
            int lowest = at.getY() - ROOF_CLEARANCE * 2;
            while (at.getY() > lowest && !chunk.getBlockState(at).isAir()) {
                at.move(0, -1, 0);
            }
        } else {
            at.setY(chunk.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()));
        }
        MapColor colour = chunk.getBlockState(at).getMapColor(level, at);
        while (colour == MapColor.NONE && at.getY() > level.getMinBuildHeight()) {
            at.move(0, -1, 0);
            colour = chunk.getBlockState(at).getMapColor(level, at);
        }
        return colour;
    }

    private static int depth(LevelChunk chunk, BlockPos surface) {
        BlockPos.MutableBlockPos at = surface.mutable();
        while (!chunk.getFluidState(at).isEmpty()) {
            at.move(0, -1, 0);
        }
        return surface.getY() - at.getY();
    }
}
