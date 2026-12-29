package org.psw.carpetplayerguard.mixin;

import carpet.helpers.CommandSourceRequirement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.server.permissions.Permissions;
import org.psw.carpetplayerguard.GuardConfig;
import org.psw.carpetplayerguard.SubcommandGate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Minecraft builds each player's command tree (and answers completion requests) by testing node
 * requirements against a {@link SuggestionContext}. Execution uses a different context type, so
 * answering "no" here hides a node without blocking the command.
 */
@Mixin(value = CommandSourceRequirement.class, remap = false)
public class SuggestionFilterMixin {

    @Shadow
    @Final
    private Predicate<CommandSourceStack> requirement;

    @Inject(method = "test(Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z",
            at = @At("HEAD"), cancellable = true)
    private void carpetplayerguard$filterSuggestions(PermissionSetSupplier context,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (requirement instanceof SubcommandGate gate
                && context instanceof SuggestionContext suggestions
                && suggestions.entity() instanceof ServerPlayer
                && !context.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                && !gate.isSuggested(GuardConfig.rules())) {
            cir.setReturnValue(false);
        }
    }
}
