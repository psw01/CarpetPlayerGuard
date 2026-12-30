package org.psw.carpetplayerguard;

import java.util.concurrent.ThreadLocalRandom;

/** Everything the mod says to players. */
public final class Messages {
    private Messages() {
    }

    private static final String[] BANNED = {
            "'%s' is on the naughty list. Nice try, though.",
            "You typed '%s'. The server read it, laughed, and did nothing.",
            "'%s'? In THIS economy? Absolutely not.",
            "The council of friends who can't behave has revoked your '%s' privileges."
    };
    private static final String[] TOO_LONG = {
            "Whoa, novelist. '%s' only takes %d section(s). Save the sequel.",
            "That's a lot of words for '%s'. You get %d section(s). Use them wisely.",
            "Nobody asked for the director's cut of '%s'. Maximum %d section(s)."
    };
    private static final String[] TOO_FAR = {
            "Your arms are not that long. Get within %d blocks.",
            "Remote control bots? What is this, a drone strike? Come within %d blocks.",
            "The bot can't hear you from there. Try walking. Within %d blocks, please."
    };
    private static final String[] WRONG_WORLD = {
            "That's in another dimension. Your Wi-Fi does not reach the Nether.",
            "Cross-dimensional bot puppetry is not in your subscription.",
            "Wrong world, traveller. Go there yourself."
    };
    private static final String[] COOLDOWN = {
            "Your bot is not a light switch. Wait %d more second(s).",
            "Spawn, despawn, spawn, despawn... the bot is dizzy. %d second(s).",
            "Easy, redstone goblin. %d second(s) to go."
    };

    private static String pick(String[] options) {
        return options[ThreadLocalRandom.current().nextInt(options.length)];
    }

    public static String banned(String command) {
        return pick(BANNED).formatted(command);
    }

    public static String tooLong(String command, int max) {
        return pick(TOO_LONG).formatted(command, max);
    }

    public static String tooFar(double radius) {
        return pick(TOO_FAR).formatted((int) radius);
    }

    public static String wrongWorld() {
        return pick(WRONG_WORLD);
    }

    public static String cooldown(long seconds) {
        return pick(COOLDOWN).formatted(seconds);
    }

    public static String noSpawning() {
        return "Bot spawning is disabled. The bot factory is on strike. Do your own AFKing.";
    }

    public static String wrongSpawnName(String allowed) {
        return "That's not your child. You may only summon " + allowed + ".";
    }

    public static String notYourBot(String first, String second) {
        return "Hands off! That puppet isn't yours. You control yourself, " + first + ", " + second
                + ", ... and your own bad decisions.";
    }

    public static String stalking() {
        return "Stalking other people's bots is frowned upon. Find your own.";
    }

    public static String noSuchBot(String name) {
        return "No bot called " + name + " is online. It has either left or never existed, like your excuses.";
    }

    public static String found(String name, String where) {
        return "Found " + name + " loitering at " + where + ".";
    }

    public static String abandoned() {
        return "Owner abandoned it. So tragic.";
    }

    public static String confused() {
        return "I couldn't work out what you just typed, so the answer is no. Very creative, though.";
    }
}
