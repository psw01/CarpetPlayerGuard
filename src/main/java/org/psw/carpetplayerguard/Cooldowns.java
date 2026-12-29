package org.psw.carpetplayerguard;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Per-bot cooldown between spawns and kills, so bots cannot be used as a flickering switch. */
public final class Cooldowns {
    private final Map<String, Long> lastUse = new HashMap<>();

    /** Returns 0 and starts the cooldown if the bot is ready, otherwise the seconds still to wait. */
    public synchronized long tryUse(String bot, int seconds, long nowMillis) {
        if (seconds <= 0) return 0;
        String key = bot.toLowerCase(Locale.ROOT);
        Long last = lastUse.get(key);
        if (last != null) {
            long left = last + seconds * 1000L - nowMillis;
            if (left > 0) return (left + 999) / 1000;
        }
        lastUse.put(key, nowMillis);
        return 0;
    }
}
