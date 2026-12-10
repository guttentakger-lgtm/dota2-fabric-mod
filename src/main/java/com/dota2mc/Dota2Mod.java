package com.dota2mc;

import com.dota2mc.command.DotaCommand;
import com.dota2mc.item.ModItems;
import com.dota2mc.system.HeroManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

public class Dota2Mod implements ModInitializer {
    public static final String MOD_ID = "dota2mc";

    @Override
    public void onInitialize() {
        ModItems.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            DotaCommand.register(dispatcher);
        });

        // Отслеживаем получение урона (для сбивания Blink Dagger и пассивок)
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (entity instanceof ServerPlayer victim && source.getEntity() instanceof ServerPlayer) {
                HeroManager.recordPlayerDamage(victim);
            }
            if (source.getEntity() instanceof ServerPlayer attacker) {
                HeroManager.onAttackHit(attacker, entity, damageTaken);
            }
        });

        // Тик-обработчик активных способностей (Blade Fury, Healing Ward, Omnislash, BKB)
        ServerTickEvents.END_SERVER_TICK.register(HeroManager::tickServer);
    }
}
