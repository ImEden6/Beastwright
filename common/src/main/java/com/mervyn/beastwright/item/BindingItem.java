package com.mervyn.beastwright.item;

import com.mervyn.beastwright.BWConfig;
import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.HeartState;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BindingItem extends Item {

    public static final String TAMED = "beastwright:tamed";
    public static final String OWNER_PREFIX = "beastwright:owner=";
    private static final int HEART_CHUNKS = 4;

    public BindingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof LairKeeper boss)
                || !target.getType().is(BWEntities.TAMEABLE_BOSSES)
                || !target.isAlive()
                || target.getTags().contains(LairHeartBlockEntity.VAELITH_TAMED)) {
            return InteractionResult.PASS;
        }
        if (boss.tamed()) {
            if (!player.getUUID().equals(boss.getOwnerUUID())
                    || player.level() instanceof ServerLevel level && TamedBosses.get(level.getServer()).boss(boss.getUUID()) != null) {
                return InteractionResult.PASS;
            }
        } else if (boss.getHealth() > boss.getMaxHealth() * BWConfig.get().tameAtHealth()) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            boss.tame(player);
            TamedBosses.get(level.getServer()).bind(boss);
            give(stack, player, hand, boss.getUUID(), level);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        boolean heart = state.is(BWBlocks.LAIR_HEART.get());
        if (player == null || !player.isSecondaryUseActive() || !heart && !state.is(BWBlocks.REWARD_VAULT.get())) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            TamedBosses bosses = TamedBosses.get(level.getServer());
            for (LairHeartBlockEntity lair : heart ? List.of((LairHeartBlockEntity) level.getBlockEntity(pos)) : lairsAround(level, pos)) {
                for (HeartState.Boss boss : lair.state().bosses()) {
                    UUID id = boss.uuid();
                    TamedBosses.Boss record = id == null ? null : bosses.boss(id);
                    if (record != null && record.owner().equals(player.getUUID()) && bosses.recall(id, level.getServer())) {
                        give(context.getItemInHand(), player, context.getHand(), id, level);
                        return InteractionResult.CONSUME;
                    }
                }
            }
            player.displayClientMessage(Component.translatable("message.beastwright.locket.nothing_here"), true);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static List<LairHeartBlockEntity> lairsAround(ServerLevel level, BlockPos vault) {
        List<LairHeartBlockEntity> lairs = new ArrayList<>();
        ChunkPos.rangeClosed(new ChunkPos(vault), HEART_CHUNKS).forEach(at -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk == null) {
                return;
            }
            for (BlockEntity entity : chunk.getBlockEntities().values()) {
                if (entity instanceof LairHeartBlockEntity lair && lair.arena().contains(Vec3.atCenterOf(vault))) {
                    lairs.add(lair);
                }
            }
        });
        return lairs;
    }

    private static void give(ItemStack empty, Player player, InteractionHand hand, UUID boss, ServerLevel level) {
        ItemStack bound = new ItemStack(BWItems.BOUND_LOCKET.get());
        BoundBoss.of(boss, level.getServer()).putOn(bound);
        if (!player.getAbilities().instabuild) {
            empty.shrink(1);
        }
        if (empty.isEmpty()) {
            player.setItemInHand(hand, bound);
        } else {
            player.getInventory().placeItemBackInInventory(bound);
        }
    }
}
