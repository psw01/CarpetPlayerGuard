package org.psw.carpetplayerguard;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Naming rules for the fake players a player owns: {@code <prefix><n>_<base>}, or {@code <prefix><base>}
 * in single-bot mode. {@code base} is the player's name, cut so the result fits Minecraft's 16 characters.
 * <p>
 * Single-bot mode with an empty prefix keeps the {@code 1_} number, because a bot cannot use its owner's own name.
 */
public record BotNames(String prefix, boolean single) {
    public static final int MAX_NAME_LENGTH = 16;
    public static final int MAX_BOT_NUMBER = 99;
    /** Longest prefix accepted, so that some of the player's name always remains. */
    public static final int MAX_PREFIX_LENGTH = 10;

    // No leading zero: "01_Steve" must not count as a second name for bot 1.
    private static final Pattern NUMBERED = Pattern.compile("([1-9][0-9]?)_(.+)");

    private boolean numbered() {
        return !single || prefix.isEmpty();
    }

    /** The spawn limit that applies, given the configured one. */
    public int limit(int maxBots) {
        return single ? Math.min(maxBots, 1) : maxBots;
    }

    /** The player's name as it appears in the bot's name. */
    public String baseName(String playerName) {
        int room = MAX_NAME_LENGTH - prefix.length() - (numbered() ? 3 : 0); // 3 = "99_"
        return playerName.length() > room ? playerName.substring(0, room) : playerName;
    }

    /** The exact name of the player's bot number {@code n}. */
    public String botName(String playerName, int n) {
        return prefix + (numbered() ? n + "_" : "") + baseName(playerName);
    }

    /**
     * The bot number {@code target} has as one of {@code playerName}'s bots
     * (case-insensitive, like Minecraft's player lookup), or -1 if it is not one.
     */
    public int ownedBotNumber(String playerName, String target) {
        if (!target.regionMatches(true, 0, prefix, 0, prefix.length())) return -1;
        String rest = target.substring(prefix.length());
        if (!numbered()) return rest.equalsIgnoreCase(baseName(playerName)) ? 1 : -1;
        Matcher m = NUMBERED.matcher(rest);
        if (!m.matches() || !m.group(2).equalsIgnoreCase(baseName(playerName))) return -1;
        int n = Integer.parseInt(m.group(1));
        return single && n != 1 ? -1 : n;
    }

    /** Whether {@code name} has the shape of anybody's bot. */
    public boolean isBotName(String name) {
        if (!name.regionMatches(true, 0, prefix, 0, prefix.length())) return false;
        String rest = name.substring(prefix.length());
        return numbered() ? NUMBERED.matcher(rest).matches() : !rest.isEmpty();
    }

    /** Whether {@code target} is exactly a name the player may spawn with the given limit. */
    public boolean isSpawnable(String playerName, String target, int maxBots) {
        int n = ownedBotNumber(playerName, target);
        return n >= 1 && n <= limit(maxBots) && target.equals(botName(playerName, n));
    }

    /** Readable list of allowed names for error messages. */
    public String describeAllowed(String playerName, int maxBots) {
        int max = limit(maxBots);
        if (max <= 0) return "";
        if (max == 1) return botName(playerName, 1);
        return botName(playerName, 1) + " ~ " + botName(playerName, max);
    }
}
