package com.dota2mc.item;

import com.dota2mc.system.HeroManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BlinkDaggerItem extends Item {
    public BlinkDaggerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (HeroManager.isBlinkDamaged(serverPlayer)) {
                serverPlayer.displayClientMessage(Component.literal("§cBlink Dagger сбит уроном!"), true);
                return InteractionResult.FAIL;
            }

            Vec3 eyePos = serverPlayer.getEyePosition();
            Vec3 lookVec = serverPlayer.getLookAngle();
            Vec3 targetPos = eyePos.add(lookVec.scale(12.0));

            BlockHitResult hit = level.clip(new ClipContext(eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, serverPlayer));
            Vec3 finalPos = hit.getLocation().subtract(lookVec.scale(0.6));

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, serverPlayer.getX(), serverPlayer.getY() + 1, serverPlayer.getZ(), 25, 0.3, 0.5, 0.3, 0.1);
                serverLevel.playSound(null, serverPlayer.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
            }

            serverPlayer.teleportTo(finalPos.x, finalPos.y, finalPos.z);
            serverPlayer.getCooldowns().addCooldown(stack, 300); // 15 секунд (300 тиков)
        }
        return InteractionResult.SUCCESS;
    }
}
