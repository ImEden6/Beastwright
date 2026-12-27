package com.mervyn.beastwright.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

public class ForgeRewardVaultBlockEntity extends RewardVaultBlockEntity {

    public ForgeRewardVaultBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected IItemHandler createUnSidedHandler() {
        return new InvWrapper(this) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return sealed() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
            }
        };
    }
}
