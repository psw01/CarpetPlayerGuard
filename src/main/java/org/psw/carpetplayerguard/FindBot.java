package org.psw.carpetplayerguard;

import carpet.patches.EntityPlayerMPFake;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/** {@code /player <name> find}: tells you where your bot is and makes it glow for you alone. */
public final class FindBot {
    private FindBot() {
    }

    public static int run(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        CommandRules rules = GuardConfig.rules();
        String target = StringArgument.getString(context, "player");
        ServerPlayer sender = source.isPlayer() ? source.getPlayer() : null;
        boolean restricted = sender != null
                && !source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);

        if (!rules.find()) {
            source.sendFailure(Component.literal(Messages.banned("find")));
            return 0;
        }
        if (restricted && !target.equalsIgnoreCase(sender.getScoreboardName())
                && rules.names().ownedBotNumber(sender.getScoreboardName(), target) < 0) {
            source.sendFailure(Component.literal(Messages.stalking()));
            return 0;
        }
        ServerPlayer bot = source.getServer().getPlayerList().getPlayerByName(target);
        if (!(bot instanceof EntityPlayerMPFake)) {
            source.sendFailure(Component.literal(Messages.noSuchBot(target)));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(Messages.found(target, whereIs(bot))), false);
        if (sender != null && rules.glowSeconds() > 0) {
            GuardExtension.INSTANCE.glow(sender, bot, rules.glowSeconds());
        }
        return 1;
    }

    public static String whereIs(ServerPlayer bot) {
        return "%d %d %d in %s".formatted((int) Math.floor(bot.position().x), (int) Math.floor(bot.position().y),
                (int) Math.floor(bot.position().z), bot.level().dimension().identifier());
    }
}
