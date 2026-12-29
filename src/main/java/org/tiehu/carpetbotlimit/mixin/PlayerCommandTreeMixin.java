package org.tiehu.carpetbotlimit.mixin;

import carpet.commands.PlayerCommand;
import carpet.helpers.CommandSourceRequirement;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.tiehu.carpetbotlimit.SubcommandGate;

/** Labels the subcommand nodes right after Carpet registers /player. */
@Mixin(PlayerCommand.class)
public class PlayerCommandTreeMixin {

    @SuppressWarnings("unchecked")
    @Inject(method = "register", at = @At("RETURN"))
    private static void carpetbotlimit$labelSubcommands(CommandDispatcher<CommandSourceStack> dispatcher,
                                                        CommandBuildContext buildContext, CallbackInfo ci) {
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild("player");
        if (root == null) return;
        CommandNode<CommandSourceStack> name = root.getChild("player");
        if (name == null) return;
        for (CommandNode<CommandSourceStack> child : name.getChildren()) {
            // Carpet puts no requirement on these nodes, so nothing is lost by replacing it.
            ((CommandNodeAccessor<CommandSourceStack>) (Object) child).carpetbotlimit$setRequirement(
                    new CommandSourceRequirement<CommandSourceStack>(new SubcommandGate(child.getName())));
        }
    }
}
