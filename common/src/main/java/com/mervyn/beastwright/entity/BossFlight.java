package com.mervyn.beastwright.entity;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;

public class BossFlight extends FlyingPathNavigation {

    public BossFlight(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        nodeEvaluator = new Evaluator();
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, maxVisitedNodes);
    }

    // Vanilla looks at every block of a boss-sized body again for each step of the path, which takes most of a tick
    private static class Evaluator extends FlyNodeEvaluator {
        private final Long2ObjectMap<BlockPathTypes> seen = new Long2ObjectOpenHashMap<>();

        @Override
        public void prepare(PathNavigationRegion level, Mob mob) {
            seen.clear();
            super.prepare(level, mob);
        }

        @Override
        public void done() {
            seen.clear();
            super.done();
        }

        @Override
        public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z) {
            long pos = BlockPos.asLong(x, y, z);
            BlockPathTypes type = seen.get(pos);
            if (type == null) {
                type = super.getBlockPathType(level, x, y, z);
                seen.put(pos, type);
            }
            return type;
        }
    }
}
