package com.dota2mc.command;

import com.dota2mc.system.HeroManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class DotaCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("dota")
            .then(Commands.literal("hero")
                .then(Commands.argument("name", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String heroName = StringArgumentType.getString(ctx, "name");
                        HeroManager.selectHero(player, heroName);
                        return 1;
                    })
                )
            )
        );
    }
}
