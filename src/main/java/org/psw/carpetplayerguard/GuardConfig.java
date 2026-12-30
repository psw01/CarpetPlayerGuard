package org.psw.carpetplayerguard;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.Properties;

/**
 * Settings read from {@code config/carpetplayerguard.properties}.
 * <p>
 * The file is re-read automatically whenever its modification time changes,
 * so edits take effect without restarting the server.
 */
public final class GuardConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("CarpetPlayerGuard");

    public static final String KEY_MAX_BOTS = "max-bots-per-player";
    public static final int DEFAULT_MAX_BOTS = 3;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("carpetplayerguard.properties");

    private static int maxBotsPerPlayer = DEFAULT_MAX_BOTS;
    private static FileTime loadedAt = null;
    private static CommandRules rules = CommandRules.from(new Properties(), LOGGER::warn);

    private GuardConfig() {
    }

    /** Highest bot number a non-OP player may spawn (0 = cannot spawn any). */
    public static synchronized int maxBotsPerPlayer() {
        reloadIfChanged();
        return maxBotsPerPlayer;
    }

    /** The command, range, cooldown and suggestion rules for non-OP players. */
    public static synchronized CommandRules rules() {
        reloadIfChanged();
        return rules;
    }

    /** Re-reads the file now. Returns false if it could not be read. */
    public static synchronized boolean reload() {
        if (!Files.isReadable(FILE)) return false;
        loadedAt = null;
        return reloadIfChanged();
    }

    /** Replaces the file with the defaults, keeping the old one as .bak. */
    public static synchronized boolean regenerate() {
        try {
            if (Files.exists(FILE)) {
                Files.copy(FILE, FILE.resolveSibling(FILE.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Could not back up {}, leaving it alone", FILE, e);
            return false;
        }
        return writeDefault() && reload();
    }

    public static synchronized void load() {
        if (!Files.exists(FILE)) {
            writeDefault();
        }
        loadedAt = null;
        reloadIfChanged();
    }

    private static boolean reloadIfChanged() {
        FileTime modified;
        try {
            modified = Files.getLastModifiedTime(FILE);
        } catch (IOException e) {
            return false; // file missing or unreadable: keep current values
        }
        if (modified.equals(loadedAt)) return true;
        loadedAt = modified;

        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            LOGGER.error("Failed to read {}, keeping max-bots-per-player={}", FILE, maxBotsPerPlayer, e);
            return false;
        }

        rules = CommandRules.from(props, message -> LOGGER.warn("{}: {}", FILE.getFileName(), message));

        String raw = props.getProperty(KEY_MAX_BOTS, String.valueOf(DEFAULT_MAX_BOTS)).trim();
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            LOGGER.error("Invalid {}='{}' in {}, keeping {}", KEY_MAX_BOTS, raw, FILE, maxBotsPerPlayer);
            return false;
        }
        int clamped = Math.clamp(value, 0, BotNames.MAX_BOT_NUMBER);
        if (clamped != value) {
            LOGGER.warn("{}={} is out of range 0-{}, using {}", KEY_MAX_BOTS, value, BotNames.MAX_BOT_NUMBER, clamped);
        }
        maxBotsPerPlayer = clamped;
        LOGGER.info("Loaded {}: {}={}", FILE.getFileName(), KEY_MAX_BOTS, maxBotsPerPlayer);
        return true;
    }

    private static boolean writeDefault() {
        String content = """
                # CarpetPlayerGuard settings (changes are picked up automatically, no restart needed)
                #
                # How many fake players each non-OP player may spawn, 0-%d.
                # Bots are named 1_<player>, 2_<player>, ... (see bot-prefix and single-bot-mode below).
                # Long player names are cut so the bot name fits in 16 characters.
                # 0 means non-OP players cannot spawn fake players at all.
                %s=%d

                """.formatted(BotNames.MAX_BOT_NUMBER,
                KEY_MAX_BOTS, DEFAULT_MAX_BOTS) + CommandRules.DEFAULTS;
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Failed to write default config {}", FILE, e);
            return false;
        }
        return true;
    }
}
