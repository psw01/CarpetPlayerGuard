package org.psw.carpetplayerguard;

import net.minecraft.commands.CommandSourceStack;

import java.util.function.Predicate;

/**
 * The requirement put on {@code /player} (command == null) and on each of its top-level subcommands.
 * Execution is only limited by {@code original}; the mod's rules are enforced in
 * {@code PlayerCommandMixin}, which can explain why. Hiding from tab completion happens in
 * {@code SuggestionFilterMixin}, which recognises nodes by this class.
 */
public record SubcommandGate(String command, Predicate<CommandSourceStack> original)
        implements Predicate<CommandSourceStack> {
    @Override
    public boolean test(CommandSourceStack source) {
        return original.test(source);
    }

    /** Whether a non-OP player should see this node in tab completion. */
    public boolean isSuggested(CommandRules rules) {
        return command == null
                ? rules.suggestions() != CommandRules.Suggestions.HIDDEN
                : rules.showSuggestion(command);
    }
}
