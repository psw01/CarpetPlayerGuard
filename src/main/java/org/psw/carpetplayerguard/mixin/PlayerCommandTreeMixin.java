package org.psw.carpetplayerguard.mixin;

import carpet.commands.PlayerCommand;
import carpet.helpers.CommandSourceRequirement;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.psw.carpetplayerguard.FindBot;
import org.psw.carpetplayerguard.GuardConfig;
import org.psw.carpetplayerguard.SubcommandGate;

/** Right after Carpet registers /player: gate its nodes, add aliases and the reload command. */
@Mixin(PlayerCommand.class)
public class PlayerCommandTreeMixin {

    @Inject(method = "register", at = @At("RETURN"))
    private static void carpetplayerguard$labelSubcommands(CommandDispatcher<CommandSourceStack> dispatcher,
                                                        CommandBuildContext buildContext, CallbackInfo ci) {
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild("player");
        if (root == null) return;
        CommandNode<CommandSourceStack> name = root.getChild("player");
        if (name == null) return;
        name.addChild(Commands.literal("find").executes(FindBot::run).build());
        carpetplayerguard$gate(root, null);
        for (CommandNode<CommandSourceStack> child : name.getChildren()) {
            carpetplayerguard$gate(child, child.getName());
        }

        for (String alias : GuardConfig.rules().aliases()) {
            if (dispatcher.getRoot().getChild(alias) != null) {
                LoggerFactory.getLogger("CarpetPlayerGuard").warn("Alias /{} is already a command, skipping", alias);
                continue;
            }
            dispatcher.register(Commands.literal(alias).requires(root.getRequirement()).redirect(root));
        }

        dispatcher.register(Commands.literal("carpetplayerguard")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("reload").executes(context -> {
                    CommandSourceStack source = context.getSource();
                    if (!GuardConfig.reload()) {
                        source.sendFailure(Component.literal("The config has a problem. Check the server log."));
                        return 0;
                    }
                    carpetplayerguard$resendCommands(source.getServer());
                    source.sendSuccess(() -> Component.literal(
                            "Rules reloaded. The leash has been adjusted. (Check the log for complaints.)"), true);
                    return 1;
                }))
                .then(Commands.literal("regenerate")
                        .executes(context -> {
                            context.getSource().sendFailure(Component.literal(
                                    "This wipes your settings (a .bak is kept). Run /carpetplayerguard regenerate confirm."));
                            return 0;
                        })
                        .then(Commands.literal("confirm").executes(context -> {
                            CommandSourceStack source = context.getSource();
                            if (!GuardConfig.regenerate()) {
                                source.sendFailure(Component.literal("Could not regenerate the config. Check the server log."));
                                return 0;
                            }
                            carpetplayerguard$resendCommands(source.getServer());
                            source.sendSuccess(() -> Component.literal(
                                    "Factory settings restored. Your old ones are in the .bak file."), true);
                            return 1;
                        }))));
    }

    /** Resends command trees so suggestion changes show without rejoining. */
    @Unique
    private static void carpetplayerguard$resendCommands(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getCommands().sendCommands(player);
        }
    }

    @SuppressWarnings("unchecked")
    @Unique
    private static void carpetplayerguard$gate(CommandNode<CommandSourceStack> node, String command) {
        ((CommandNodeAccessor<CommandSourceStack>) (Object) node).carpetplayerguard$setRequirement(
                new CommandSourceRequirement<CommandSourceStack>(new SubcommandGate(command, node.getRequirement())));
    }
}
