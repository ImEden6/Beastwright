package com.mervyn.beastwright.block;

import com.mervyn.beastwright.lair.Course;
import com.mervyn.beastwright.lair.Helm;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HouseWheelBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<HouseWheelBlock> CODEC = simpleCodec(HouseWheelBlock::new);
    public static final EnumProperty<Course> MODE = EnumProperty.create("mode", Course.class);

    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 20.0, 15.0);
    private static final double DIAL_FROM = 13.0 / 16.0;
    private static final double DIAL = 5.0 / 16.0;
    private static final double HUB = 3.0 / 16.0;

    public HouseWheelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, Course.STILL));
    }

    @Override
    protected MapCodec<HouseWheelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MODE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            Direction right = state.getValue(FACING).getCounterClockWise();
            double across = Vec3.atLowerCornerOf(right.getNormal()).dot(hit.getLocation().subtract(pos.getCenter()));
            double middle = hit.getLocation().y - pos.getY() > DIAL_FROM ? DIAL : HUB;
            Helm.use(server, pos, Math.abs(across) < middle ? 0 : (int) Math.signum(across));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
