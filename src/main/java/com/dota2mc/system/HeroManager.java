package com.dota2mc.system;

import com.dota2mc.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class HeroManager {
    private static final Map<UUID, String> PLAYER_HERO = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAMAGE_TICK = new HashMap<>();
    private static final Map<UUID, Integer> BKB_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> BLADE_FURY_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> OMNISLASH_JUMPS = new HashMap<>();
    private static final List<HealingWard> WARDS = new ArrayList<>();

    private record HealingWard(ServerLevel level, Vec3 pos, UUID owner, int ticksLeft) {}

    public static void selectHero(ServerPlayer player, String heroId) {
        String id = heroId.toLowerCase(Locale.ROOT);
        PLAYER_HERO.put(player.getUUID(), id);
        player.getInventory().clearContent();

        if (id.equals("juggernaut")) {
            player.getInventory().add(new ItemStack(ModItems.SKILL_Q));
            player.getInventory().add(new ItemStack(ModItems.SKILL_W));
            player.getInventory().add(new ItemStack(ModItems.SKILL_R));
            player.displayClientMessage(Component.literal("§aВыбран герой: §6Juggernaut §7(Пассивка: Blade Dance)"), false);
        } else {
            player.displayClientMessage(Component.literal("§cНеизвестный герой. Доступен: juggernaut"), false);
        }
    }

    public static void recordPlayerDamage(ServerPlayer player) {
        LAST_DAMAGE_TICK.put(player.getUUID(), player.level().getGameTime());
    }

    public static boolean isBlinkDamaged(ServerPlayer player) {
        long last = LAST_DAMAGE_TICK.getOrDefault(player.getUUID(), -1000L);
        return (player.level().getGameTime() - last) < 60; // 3 секунды (60 тиков)
    }

    public static void activateBkb(ServerPlayer player, int ticks) {
        BKB_TICKS.put(player.getUUID(), ticks);
    }

    public static void onAttackHit(ServerPlayer attacker, LivingEntity target, float damage) {
        String hero = PLAYER_HERO.getOrDefault(attacker.getUUID(), "");
        // Пассивка Juggernaut: Blade Dance (35% шанс крита x1.8)
        if (hero.equals("juggernaut") && attacker.getRandom().nextFloat() < 0.35f) {
            target.hurt(attacker.damageSources().playerAttack(attacker), damage * 0.8f);
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 15, 0.3, 0.4, 0.3, 0.2);
                sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.1f);
            }
        }
    }

    public static int castHeroSkill(ServerPlayer player, int slot) {
        String hero = PLAYER_HERO.getOrDefault(player.getUUID(), "");
        if (!hero.equals("juggernaut")) {
            player.displayClientMessage(Component.literal("§cСначала выберите героя: /dota hero juggernaut"), true);
            return 0;
        }

        if (slot == 1) { // Blade Fury (Q)
            BLADE_FURY_TICKS.put(player.getUUID(), 100); // 5 секунд
            activateBkb(player, 100); // Иммунитет к магии во время крутилки
            player.displayClientMessage(Component.literal("§eBlade Fury!"), true);
            return 280; // 14 сек КД
        } else if (slot == 2) { // Healing Ward (W)
            WARDS.add(new HealingWard((ServerLevel) player.level(), player.position(), player.getUUID(), 200)); // 10 сек
            player.displayClientMessage(Component.literal("§aHealing Ward установлен!"), true);
            return 400; // 20 сек КД
        } else if (slot == 3) { // Omnislash (R)
            OMNISLASH_JUMPS.put(player.getUUID(), 6); // 6 прыжков
            activateBkb(player, 40);
            player.displayClientMessage(Component.literal("§6OMNISLASH!"), true);
            return 800; // 40 сек КД
        }
        return 0;
    }

    public static void tickServer(MinecraftServer server) {
        // Обработка BKB (снятие негативных эффектов и тушение огня)
        Iterator<Map.Entry<UUID, Integer>> bkbIt = BKB_TICKS.entrySet().iterator();
        while (bkbIt.hasNext()) {
            var entry = bkbIt.next();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            if (p == null || entry.getValue() <= 0) {
                bkbIt.remove();
                continue;
            }
            p.clearFire();
            List<MobEffectInstance> toRemove = new ArrayList<>();
            for (MobEffectInstance eff : p.getActiveEffects()) {
                if (eff.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(eff);
                }
            }
            toRemove.forEach(e -> p.removeEffect(e.getEffect()));
            if (p.level() instanceof ServerLevel sl && entry.getValue() % 5 == 0) {
                sl.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.3, 0.5, 0.3, 0.01);
            }
            entry.setValue(entry.getValue() - 1);
        }

        // Обработка Blade Fury (урон каждые 5 тиков)
        Iterator<Map.Entry<UUID, Integer>> furyIt = BLADE_FURY_TICKS.entrySet().iterator();
        while (furyIt.hasNext()) {
            var entry = furyIt.next();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            if (p == null || entry.getValue() <= 0) {
                furyIt.remove();
                continue;
            }
            if (entry.getValue() % 5 == 0 && p.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY() + 1.0, p.getZ(), 6, 1.8, 0.2, 1.8, 0.0);
                sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.5f);
                AABB box = p.getBoundingBox().inflate(3.0);
                for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != p)) {
                    target.hurt(p.damageSources().magic(), 2.5f);
                }
            }
            entry.setValue(entry.getValue() - 1);
        }

        // Обработка Omnislash (прыжок каждые 6 тиков)
        Iterator<Map.Entry<UUID, Integer>> omniIt = OMNISLASH_JUMPS.entrySet().iterator();
        while (omniIt.hasNext()) {
            var entry = omniIt.next();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            if (p == null || entry.getValue() <= 0) {
                omniIt.remove();
                continue;
            }
            if (p.level().getGameTime() % 6 == 0 && p.level() instanceof ServerLevel sl) {
                AABB box = p.getBoundingBox().inflate(8.0);
                List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
                if (!targets.isEmpty()) {
                    LivingEntity target = targets.get(p.getRandom().nextInt(targets.size()));
                    p.teleportTo(target.getX(), target.getY(), target.getZ());
                    target.hurt(p.damageSources().playerAttack(p), 6.0f);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 4, 0.5, 0.5, 0.5, 0.0);
                    sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.3f);
                    entry.setValue(entry.getValue() - 1);
                } else {
                    omniIt.remove();
                }
            }
        }

        // Обработка Healing Ward
        ListIterator<HealingWard> wardIt = WARDS.listIterator();
        while (wardIt.hasNext()) {
            HealingWard w = wardIt.next();
            if (w.ticksLeft <= 0) {
                wardIt.remove();
                continue;
            }
            if (w.ticksLeft % 10 == 0) {
                w.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, w.pos.x, w.pos.y + 0.5, w.pos.z, 10, 2.5, 0.5, 2.5, 0.0);
                AABB box = new AABB(w.pos, w.pos).inflate(4.5);
                for (ServerPlayer ally : w.level.getEntitiesOfClass(ServerPlayer.class, box)) {
                    ally.heal(1.5f);
                }
            }
            wardIt.set(new HealingWard(w.level, w.pos, w.owner, w.ticksLeft - 1));
        }
    }
}
