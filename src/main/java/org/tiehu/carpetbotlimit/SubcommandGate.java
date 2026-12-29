package org.tiehu.carpetbotlimit;

import net.minecraft.commands.CommandSourceStack;

import java.util.function.Predicate;

/**
 * A label stuck on each top-level {@code /player <name>} subcommand node so the suggestion filter can
 * recognise it, also in Minecraft's copies of the command tree. It never blocks anything itself:
 * execution is checked in {@code PlayerCommandMixin}, which can explain why.
 */
public record SubcommandGate(String command) implements Predicate<CommandSourceStack> {
    @Override
    public boolean test(CommandSourceStack source) {
        return true;
    }
}
