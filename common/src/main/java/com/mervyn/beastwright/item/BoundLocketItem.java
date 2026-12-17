package com.mervyn.beastwright.item;

import com.mervyn.beastwright.entity.LairKeeper;
import com.mervyn.beastwright.lair.TamedBosses;
import com.mervyn.beastwright.registry.BWItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class BoundLocketItem extends Item {

    public BoundLocketItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        BoundBoss held = stack.get(BWItems.BOUND_BOSS.get());
        if (held == null || !player.isSecondaryUseActive() || !(target instanceof LairKeeper keeper)
                || !keeper.getUUID().equals(held.boss()) || !keeper.isAlive()) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            TamedBosses bosses = TamedBosses.get(level.getServer());
            TamedBosses.Boss record = bosses.boss(held.boss());
            if (record == null || record.generation() != held.generation()) {
                say(player, "dead");
            } else if (!record.owner().equals(player.getUUID())) {
                say(player, "not_yours");
            } else {
                bosses.fold(keeper);
            }
            stack.set(BWItems.BOUND_BOSS.get(), held.refreshed(level.getServer()));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level instanceof ServerLevel server) {
            BlockPos at = context.getClickedPos();
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                at = at.relative(context.getClickedFace());
            }
            release(context.getItemInHand(), server, context.getPlayer(), Vec3.atBottomCenterOf(at));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel server) {
            release(stack, server, player, Vec3.atBottomCenterOf(hit.getBlockPos()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void release(ItemStack stack, ServerLevel level, Player player, Vec3 at) {
        BoundBoss held = stack.get(BWItems.BOUND_BOSS.get());
        if (held == null) {
            return;
        }
        TamedBosses bosses = TamedBosses.get(level.getServer());
        TamedBosses.Boss record = bosses.boss(held.boss());
        BoundBoss now = held.refreshed(level.getServer());
        if (now.status() == BoundBoss.Status.DEAD) {
            say(player, "dead");
        } else if (!record.owner().equals(player.getUUID())) {
            say(player, "not_yours");
        } else if (now.status() == BoundBoss.Status.OUT) {
            say(player, "already_out");
        } else if (now.status() == BoundBoss.Status.REPAIRING) {
            say(player, "repairing", now.minutes());
        } else if (!bosses.release(held.boss(), level, at, player.getYRot() + 180.0f)) {
            say(player, "no_room");
        }
        stack.set(BWItems.BOUND_BOSS.get(), held.refreshed(level.getServer()));
    }

    private static void say(Player player, String reason, Object... args) {
        player.displayClientMessage(Component.translatable("message.beastwright.locket." + reason, args), true);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        BoundBoss held = stack.get(BWItems.BOUND_BOSS.get());
        if (held == null || !(level instanceof ServerLevel server) || entity.tickCount % 20 != 0) {
            return;
        }
        BoundBoss now = held.refreshed(server.getServer());
        if (!now.equals(held)) {
            stack.set(BWItems.BOUND_BOSS.get(), now);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BoundBoss held = stack.get(BWItems.BOUND_BOSS.get());
        if (held == null) {
            return;
        }
        tooltip.add(held.name().copy().withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.beastwright.bound_locket." + held.status().getSerializedName(), held.minutes())
                .withStyle(ChatFormatting.GRAY));
    }
}
