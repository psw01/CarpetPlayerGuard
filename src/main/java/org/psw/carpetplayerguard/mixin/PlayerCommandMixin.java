package org.psw.carpetplayerguard.mixin;

import carpet.commands.PlayerCommand;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.psw.carpetplayerguard.GuardConfig;
import org.psw.carpetplayerguard.BotNames;
import org.psw.carpetplayerguard.CommandRules;
import org.psw.carpetplayerguard.Cooldowns;
import org.psw.carpetplayerguard.FindBot;
import org.psw.carpetplayerguard.Messages;
import org.psw.carpetplayerguard.Place;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Hooks the permission checks inside Carpet's {@code /player} command itself.
 * <p>
 * Every {@code /player} sub-command runs through {@code cantSpawn} (spawn) or
 * {@code cantManipulate} (all other actions, shadow and kill included), no matter how
 * the command was reached: {@code /player}, {@code /carpet:player}, a redirect or alias
 * added by another mod, {@code /execute ... run player ...}, and so on. Checking here
 * instead of matching the typed command text means none of those spellings get around the limit.
 */
@Mixin(PlayerCommand.class)
public class PlayerCommandMixin {

    @Unique
    private static final Cooldowns carpetplayerguard$cooldowns = new Cooldowns();

    @Inject(method = "cantSpawn", at = @At("HEAD"), cancellable = true)
    private static void carpetplayerguard$limitSpawn(CommandContext<CommandSourceStack> context, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer sender = carpetplayerguard$restrictedSender(context.getSource());
        if (sender == null) return;

        String playerName = sender.getScoreboardName();
        String target = StringArgument.getString(context, "player");
        int maxBots = GuardConfig.maxBotsPerPlayer();

        BotNames names = GuardConfig.rules().names();
        if (!names.isSpawnable(playerName, target, maxBots)) {
            carpetplayerguard$deny(context, cir, maxBots <= 0
                    ? Messages.noSpawning()
                    : Messages.wrongSpawnName(names.describeAllowed(playerName, maxBots)));
            return;
        }

        CommandSourceStack source = context.getSource();
        carpetplayerguard$applyRules(context, cir, sender, target, () -> {
            // Check where the bot will really appear. The source position and dimension can differ from
            // the player's own (/execute positioned, /execute in, spawn at ...).
            try {
                Vec3 pos = carpetplayerguard$hasArgument(context, "position")
                        ? Vec3Argument.getVec3(context, "position")
                        : source.getPosition();
                ResourceKey<Level> dimension = carpetplayerguard$hasArgument(context, "dimension")
                        ? DimensionArgument.getDimension(context, "dimension").dimension()
                        : source.getLevel().dimension();
                return new Place(dimension, pos);
            } catch (CommandSyntaxException e) {
                return null;
            }
        });
    }

    @Inject(method = "cantManipulate", at = @At("HEAD"), cancellable = true)
    private static void carpetplayerguard$limitControl(CommandContext<CommandSourceStack> context, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer sender = carpetplayerguard$restrictedSender(context.getSource());
        if (sender == null) return;

        String playerName = sender.getScoreboardName();
        String target = StringArgument.getString(context, "player");

        // Any of the player's own bot numbers (1-99) may be controlled, even above the current
        // spawn limit, so bots left over after the limit is lowered can still be killed.
        BotNames names = GuardConfig.rules().names();
        if (!target.equalsIgnoreCase(playerName) && names.ownedBotNumber(playerName, target) < 0) {
            carpetplayerguard$deny(context, cir, Messages.notYourBot(
                    playerName, names.describeAllowed(playerName, Math.max(1, GuardConfig.maxBotsPerPlayer()))));
            return;
        }

        ServerPlayer bot = context.getSource().getServer().getPlayerList().getPlayerByName(target);
        carpetplayerguard$applyRules(context, cir, sender, target,
                // An offline target has no position; Carpet reports that itself.
                () -> bot == null ? null : new Place(bot.level().dimension(), bot.position()));
    }

    /** Subcommand filter, length limit, range and cooldown, in that order. */
    @Unique
    private static void carpetplayerguard$applyRules(CommandContext<CommandSourceStack> context,
                                                  CallbackInfoReturnable<Boolean> cir, ServerPlayer sender,
                                                  String target, Supplier<Place> targetPlace) {
        CommandRules rules = GuardConfig.rules();
        List<String> sections = carpetplayerguard$sections(context);
        if (sections.isEmpty()) { // unrecognised command shape: fail closed
            carpetplayerguard$deny(context, cir, Messages.confused());
            return;
        }
        String command = sections.getFirst();

        if (!rules.isAllowed(command)) {
            carpetplayerguard$deny(context, cir, Messages.banned(command));
            return;
        }
        if (sections.size() > rules.maxSections(command)) {
            carpetplayerguard$deny(context, cir, Messages.tooLong(command, rules.maxSections(command)));
            return;
        }
        if (rules.needsRange(command)) {
            Place place = targetPlace.get();
            if (place != null) {
                // Measured from the player's body, not the command source.
                boolean sameWorld = place.dimension().equals(sender.level().dimension());
                Vec3 from = sender.position();
                Vec3 to = place.pos();
                if (!rules.inRange(sameWorld, to.x - from.x, to.y - from.y, to.z - from.z)) {
                    String reason = rules.sameWorld() && !sameWorld
                            ? Messages.wrongWorld()
                            : Messages.tooFar(rules.radius());
                    ServerPlayer bot = context.getSource().getServer().getPlayerList().getPlayerByName(target);
                    if (bot != null && rules.find()) {
                        reason += " It is at " + FindBot.whereIs(bot) + ". Try /player " + target + " find.";
                    }
                    carpetplayerguard$deny(context, cir, reason);
                    return;
                }
            }
        }
        if (command.equalsIgnoreCase("spawn") || command.equalsIgnoreCase("kill")) {
            long wait = carpetplayerguard$cooldowns.tryUse(target, rules.cooldownSeconds(), System.currentTimeMillis());
            if (wait > 0) carpetplayerguard$deny(context, cir, Messages.cooldown(wait));
        }
    }

    /**
     * The parsed nodes after the bot name, e.g. [attack, interval, ticks]. Read from the parse result
     * rather than the typed text, so aliases, /carpet:player and odd spacing make no difference.
     */
    @Unique
    private static List<String> carpetplayerguard$sections(CommandContext<CommandSourceStack> context) {
        List<String> sections = new ArrayList<>();
        boolean afterName = false;
        for (ParsedCommandNode<CommandSourceStack> parsed : context.getNodes()) {
            if (afterName) {
                sections.add(parsed.getNode().getName());
            } else if (parsed.getNode() instanceof ArgumentCommandNode<?, ?> && parsed.getNode().getName().equals("player")) {
                afterName = true;
            }
        }
        return sections;
    }

    @Unique
    private static boolean carpetplayerguard$hasArgument(CommandContext<CommandSourceStack> context, String name) {
        return context.getNodes().stream().anyMatch(n -> n.getNode() instanceof ArgumentCommandNode<?, ?>
                && n.getNode().getName().equals(name));
    }

    @Unique
    private static void carpetplayerguard$deny(CommandContext<CommandSourceStack> context,
                                            CallbackInfoReturnable<Boolean> cir, String message) {
        context.getSource().sendFailure(Component.literal(message));
        cir.setReturnValue(true);
    }

    /** The player who sent the command, or null when it is not a player or is an operator. */
    @Unique
    private static ServerPlayer carpetplayerguard$restrictedSender(CommandSourceStack source) {
        if (!source.isPlayer()) return null;
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return null;
        return source.getPlayer();
    }
}
