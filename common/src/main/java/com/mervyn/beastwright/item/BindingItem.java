package com.mervyn.beastwright.item;

import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.block.LairHeartBlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class BindingItem extends Item {

    public static final String TAMED = "beastwright:tamed";
    public static final String OWNER_PREFIX = "beastwright:owner=";
    public static final float TAME_HEALTH = 0.25f;

    public BindingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!target.getType().is(BWEntities.TAMEABLE_BOSSES)
                || target.getHealth() > target.getMaxHealth() * TAME_HEALTH
                || target.getTags().contains(TAMED)
                || target.getTags().contains(LairHeartBlockEntity.VAELITH_TAMED)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            target.addTag(TAMED);
            target.addTag(OWNER_PREFIX + player.getUUID());
            if (target instanceof Mob mob) {
                mob.setPersistenceRequired();
                mob.clearRestriction();
                mob.setTarget(null);
            }
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
