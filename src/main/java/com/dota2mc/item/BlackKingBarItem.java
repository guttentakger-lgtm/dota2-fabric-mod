package com.dota2mc.item;

import com.dota2mc.system.HeroManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class BlackKingBarItem extends Item {
    public BlackKingBarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            HeroManager.activateBkb(serverPlayer, 120); // 6 секунд неуязвимости к магии/эффектам
            serverPlayer.displayClientMessage(Component.literal("§6Avatar (BKB) активирован!"), true);
            level.playSound(null, serverPlayer.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.4f);
            serverPlayer.getCooldowns().addCooldown(stack, 600); // 30 секунд кулдаун для PvP баланса
        }
        return InteractionResult.SUCCESS;
    }
}
