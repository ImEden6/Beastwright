package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.block.RewardVaultBlockEntity;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public class BWBlockEntities {

    public static final Supplier<BlockEntityType<RewardVaultBlockEntity>> REWARD_VAULT = Services.REGISTRY.registerBlockEntity(
            "reward_vault",
            RewardVaultBlockEntity::new,
            BWBlocks.REWARD_VAULT
    );

    public static void init() {
    }
}
