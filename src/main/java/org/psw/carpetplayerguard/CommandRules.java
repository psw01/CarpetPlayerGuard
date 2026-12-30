package org.psw.carpetplayerguard;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The configurable rules for non-OP players. Plain Java with no Minecraft types, so it can be tested.
 * <p>
 * A "section" is one node of the parsed command after the bot name: {@code attack interval 20}
 * has 3, {@code spawn at 0 ~ 0} has 3 (the coordinates are a single section).
 */
public record CommandRules(
        Mode mode,
        Set<String> commands,
        int defaultMaxSections,
        Map<String, Integer> maxSections,
        Set<String> rangeCommands,
        double radius,
        boolean sameWorld,
        int cooldownSeconds,
        Suggestions suggestions,
        Set<String> aliases,
        BotNames names,
        boolean find,
        int glowSeconds,
        boolean autoRemove,
        int autoRemoveSeconds,
        boolean skipMojangLookup) {

    public enum Mode { WHITELIST, BLACKLIST, OFF }

    public enum Suggestions { ALLOWED, HIDDEN, ALL }

    public static final String DEFAULTS = """
            # whitelist = only the listed subcommands work. blacklist = the listed ones do not. off = no filtering.
            command-mode=whitelist
            # Top-level /player subcommands, comma separated, not case sensitive.
            commands=spawn,kill,stop,move,look,turn,jump,attack,use,sneak,unsneak,sprint,unsprint,dismount

            # Longest command allowed, counted in sections starting at the subcommand.
            # "spawn" = 1, "move forward" = 2, "attack interval 20" = 3. "spawn at 0 ~ 0" = 3 (coordinates are 1 section).
            max-sections-default=1
            max-sections.spawn=1
            max-sections.move=2
            max-sections.look=2
            max-sections.turn=2
            max-sections.jump=3
            max-sections.attack=3
            max-sections.use=3
            max-sections.hotbar=2
            max-sections.drop=2
            max-sections.dropStack=2

            # Which subcommands require you to be near the bot (for spawn: near the spawn point).
            # * = all of them, empty = none.
            range-commands=spawn,kill
            # Radius in blocks. 0 = no distance limit.
            range-radius=16
            # true = you must also be in the same world (dimension) as the bot.
            range-same-world=true

            # Seconds before the same bot can be spawned or killed again. 0 = off.
            spawn-kill-cooldown-seconds=3

            # Tab completion: allowed = only subcommands you may run, hidden = no /player at all, all = everything.
            # This is cosmetic. Allowed commands still work when typed by hand.
            # Players must rejoin to see a change here.
            suggestions=allowed

            # Extra names for /player, comma separated (a-z, 0-9, _ and -). Example: bot,p
            # Changes need a server restart.
            aliases=

            # One fake player per player, also implied by max-bots-per-player=1.
            # The bot is then <prefix><your name>, e.g. Clanker_Steve.
            single-bot-mode=false
            # Put in front of every bot name. Up to 10 of a-z, A-Z, 0-9 and _. Leave empty for none.
            # With single-bot-mode and no prefix the bot is 1_<name>, as it cannot use your own name.
            bot-prefix=

            # /player <bot> find: prints where your bot is and makes it glow, for you only.
            find-enabled=true
            find-glow-seconds=15

            # Remove a player's bots when they have been disconnected for this long.
            auto-remove-on-disconnect=false
            auto-remove-delay-seconds=300

            # Do not ask Mojang about bot names, which avoids "Could not lookup user whitelist entry" errors.
            # Bots then always get an offline UUID (no real account's skin, even if the name is taken).
            # Only applies to names that follow the bot naming above.
            skip-mojang-lookup=true
            """;

    /**
     * Reads the rules. A missing key takes its default. A bad value is reported and takes its default,
     * except {@code command-mode}, which falls back to whitelist so a typo never unlocks everything.
     */
    public static CommandRules from(Properties props, Consumer<String> warn) {
        Map<String, Integer> limits = new HashMap<>();
        for (String name : new String[]{"spawn:1", "move:2", "look:2", "turn:2", "jump:3", "attack:3", "use:3", "hotbar:2", "drop:2", "dropstack:2"}) {
            String[] parts = name.split(":");
            limits.put(parts[0], Integer.parseInt(parts[1]));
        }
        for (String key : props.stringPropertyNames()) {
            if (!key.startsWith("max-sections.")) continue;
            String command = key.substring("max-sections.".length()).toLowerCase(Locale.ROOT);
            limits.put(command, number(props, key, limits.getOrDefault(command, 1), warn));
        }
        return new CommandRules(
                choice(props, "command-mode", Mode.WHITELIST, warn),
                list(props, "commands", "spawn,kill,stop,move,look,turn,jump,attack,use,sneak,unsneak,sprint,unsprint,dismount"),
                number(props, "max-sections-default", 1, warn),
                Map.copyOf(limits),
                list(props, "range-commands", "spawn,kill"),
                number(props, "range-radius", 16, warn),
                flag(props, "range-same-world", true, warn),
                number(props, "spawn-kill-cooldown-seconds", 3, warn),
                choice(props, "suggestions", Suggestions.ALLOWED, warn),
                aliasNames(props, warn),
                // A limit of one bot needs no numbers either.
                new BotNames(prefix(props, warn), flag(props, "single-bot-mode", false, warn)
                        || props.getProperty("max-bots-per-player", "").trim().equals("1")),
                flag(props, "find-enabled", true, warn),
                number(props, "find-glow-seconds", 15, warn),
                flag(props, "auto-remove-on-disconnect", false, warn),
                number(props, "auto-remove-delay-seconds", 300, warn),
                flag(props, "skip-mojang-lookup", true, warn));
    }

    private static Set<String> aliasNames(Properties props, Consumer<String> warn) {
        Set<String> out = new LinkedHashSet<>();
        for (String name : list(props, "aliases", "")) {
            if (name.matches("[a-z0-9_-]+") && !name.equals("player")) out.add(name);
            else warn.accept("Ignoring alias '" + name + "'");
        }
        return Set.copyOf(out);
    }

    private static String prefix(Properties props, Consumer<String> warn) {
        String raw = props.getProperty("bot-prefix", "").trim();
        if (raw.equals("\"\"")) return "";
        if (raw.matches("[A-Za-z0-9_]{0," + BotNames.MAX_PREFIX_LENGTH + "}")) return raw;
        warn.accept("Invalid bot-prefix='" + raw + "', using none");
        return "";
    }

    public boolean skipsLookup(String name) {
        return skipMojangLookup && names.isBotName(name);
    }

    public boolean isAllowed(String command) {
        String name = command.toLowerCase(Locale.ROOT);
        if (name.equals("find")) return find; // has its own switch
        return switch (mode) {
            case WHITELIST -> commands.contains(name);
            case BLACKLIST -> !commands.contains(name);
            case OFF -> true;
        };
    }

    public int maxSections(String command) {
        return maxSections.getOrDefault(command.toLowerCase(Locale.ROOT), defaultMaxSections);
    }

    public boolean needsRange(String command) {
        return rangeCommands.contains("*") || rangeCommands.contains(command.toLowerCase(Locale.ROOT));
    }

    public boolean showSuggestion(String command) {
        return switch (suggestions) {
            case ALL -> true;
            case HIDDEN -> false;
            case ALLOWED -> isAllowed(command);
        };
    }

    /** Whether a target at the given offset is close enough. */
    public boolean inRange(boolean isSameWorld, double dx, double dy, double dz) {
        if (sameWorld && !isSameWorld) return false;
        // Compared with <= so that a NaN coordinate counts as out of range.
        return radius <= 0 || dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    private static Set<String> list(Properties props, String key, String fallback) {
        Set<String> out = new LinkedHashSet<>();
        for (String part : props.getProperty(key, fallback).split(",")) {
            String name = part.trim().toLowerCase(Locale.ROOT);
            if (!name.isEmpty()) out.add(name);
        }
        return Set.copyOf(out);
    }

    private static int number(Properties props, String key, int fallback, Consumer<String> warn) {
        String raw = props.getProperty(key);
        if (raw == null) return fallback;
        try {
            int value = Integer.parseInt(raw.trim());
            if (value >= 0) return value;
        } catch (NumberFormatException ignored) {
            // reported below
        }
        warn.accept("Invalid " + key + "='" + raw + "', using " + fallback);
        return fallback;
    }

    private static boolean flag(Properties props, String key, boolean fallback, Consumer<String> warn) {
        String raw = props.getProperty(key, String.valueOf(fallback)).trim();
        if (raw.equalsIgnoreCase("true")) return true;
        if (raw.equalsIgnoreCase("false")) return false;
        warn.accept("Invalid " + key + "='" + raw + "', using " + fallback);
        return fallback;
    }

    private static <E extends Enum<E>> E choice(Properties props, String key, E fallback, Consumer<String> warn) {
        String raw = props.getProperty(key, fallback.name()).trim();
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            warn.accept("Invalid " + key + "='" + raw + "', using " + fallback.name().toLowerCase(Locale.ROOT));
            return fallback;
        }
    }
}
