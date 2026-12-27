package com.mervyn.beastwright.platform;

import com.mervyn.beastwright.block.ForgeRewardVaultBlockEntity;
import com.mervyn.beastwright.block.RewardVaultBlockEntity;
import com.mervyn.beastwright.platform.services.IPlatformHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

public class ForgePlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Forge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public RewardVaultBlockEntity rewardVault(BlockPos pos, BlockState state) {
        return new ForgeRewardVaultBlockEntity(pos, state);
    }
}
