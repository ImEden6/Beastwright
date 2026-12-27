package com.mervyn.beastwright.platform.services;

import com.mervyn.beastwright.block.RewardVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;

public interface IPlatformHelper {

    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    Path configDir();

    default RewardVaultBlockEntity rewardVault(BlockPos pos, BlockState state) {
        return new RewardVaultBlockEntity(pos, state);
    }

    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }
}
