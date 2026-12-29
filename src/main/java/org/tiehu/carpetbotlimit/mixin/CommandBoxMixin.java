package org.tiehu.carpetbotlimit.mixin;

import carpet.helpers.CommandSourceRequirement;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.server.permissions.Permissions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tiehu.carpetbotlimit.BotLimitConfig;
import org.tiehu.carpetbotlimit.CommandRules;
import org.tiehu.carpetbotlimit.SubcommandGate;

/**
 * Hides /player or its subcommands from non-OP players' tab completion. Only suggestion lookups are touched.
 * The priority is above the default so this runs before Carpet's own handler on the same method.
 * {@code require = 0}: if Minecraft changes, suggestions show again instead of the server crashing.
 */
@Mixin(value = CommandBox.class, priority = 1500)
public class CommandBoxMixin {

    @Inject(method = "canNodeRun", at = @At("HEAD"), cancellable = true, require = 0)
    private static void carpetbotlimit$filterSuggestions(CommandNode<? extends PermissionSetSupplier> node,
                                                         PermissionSetSupplier source,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (!(source instanceof SuggestionContext context)
                || !(context.entity() instanceof ServerPlayer)
                || context.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return;
        }
        CommandRules rules = BotLimitConfig.rules();
        // "hidden" drops the whole /player command: the literal "player" with a "player" argument under it.
        boolean hidePlayerRoot = rules.suggestions() == CommandRules.Suggestions.HIDDEN
                && node instanceof LiteralCommandNode<?> && node.getName().equals("player")
                && node.getChild("player") instanceof ArgumentCommandNode<?, ?>;
        boolean hideSubcommand = node.getRequirement() instanceof CommandSourceRequirement<?> custom
                && custom.requirement() instanceof SubcommandGate gate
                && !rules.showSuggestion(gate.command());
        if (hidePlayerRoot || hideSubcommand) cir.setReturnValue(false);
    }
}
