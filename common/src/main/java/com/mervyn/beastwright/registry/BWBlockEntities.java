package com.mervyn.beastwright.registry;

import com.mervyn.beastwright.block.HouseMapTableBlockEntity;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import com.mervyn.beastwright.block.RewardVaultBlockEntity;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public class BWBlockEntities {

    public static final Supplier<BlockEntityType<LairHeartBlockEntity>> LAIR_HEART = Services.REGISTRY.registerBlockEntity(
            "lair_heart",
            LairHeartBlockEntity::new,
            BWBlocks.LAIR_HEART
    );

    public static final Supplier<BlockEntityType<RewardVaultBlockEntity>> REWARD_VAULT = Services.REGISTRY.registerBlockEntity(
            "reward_vault",
            Services.PLATFORM::rewardVault,
            BWBlocks.REWARD_VAULT
    );

    public static final Supplier<BlockEntityType<HouseMapTableBlockEntity>> HOUSE_MAP_TABLE = Services.REGISTRY.registerBlockEntity(
            "house_map_table",
            HouseMapTableBlockEntity::new,
            BWBlocks.HOUSE_MAP_TABLE
    );

    public static void init() {
    }
}
