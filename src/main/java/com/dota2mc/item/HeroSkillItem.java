package com.dota2mc.item;

import com.dota2mc.system.HeroManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HeroSkillItem extends Item {
    private final int slot;

    public HeroSkillItem(Properties properties, int slot) {
        super(properties);
        this.slot = slot;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            int cooldown = HeroManager.castHeroSkill(serverPlayer, slot);
            if (cooldown > 0) {
                serverPlayer.getCooldowns().addCooldown(stack, cooldown);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.FAIL;
    }
}
