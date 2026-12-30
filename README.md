# CarpetPlayerGuard

A vibe coded leash for Carpet's `/player` command.

> **CLANKER NOTICE:** this mod was vibe coded. PSW asked, an AI (Claude) typed. It has not been audited by anyone with a serious face. Read the code before trusting it with anything you love.

This is for servers you run with friends who **cannot** listen to rules and try to break things for fun. It is **not** a serious permission system and is not meant for production servers.

Reference project: [NTU-Minecraft-Club/carpet-bot-limit](https://github.com/NTU-Minecraft-Club/carpet-bot-limit), originally by tiehu. This edition is built on it.

## Enable `/player` for non-OP players first

Carpet decides who may use `/player` at all. Run this once **as an OP**, or non-OP players will not have the command and this mod has nothing to guard:

```
/carpet setDefault commandPlayer 0
```

From the server console, leave out the leading `/`.

## What non-OP players can do

Operators are not restricted by any of this.

* Spawn only their own bots: `1_<name>`, `2_<name>`, ... up to the limit. Names over 13 characters are cut to 13.
* Control only themselves and their own bots.
* Run only the subcommands the config allows.
* Type only as much as the config allows: `spawn` yes, `spawn at 0 ~ 0` no.
* Spawn and kill only near the bot, in the same world, and not faster than the cooldown.

## Changes from the reference project

* Whitelist/blacklist for top-level subcommands.
* Per-subcommand length limit.
* Range and same-world check, measured from your body, not from where the command claims to be.
* Spawn/kill cooldown per bot.
* Tab completion can show only allowed subcommands, hide `/player` completely, or show everything.
* Funnier rejection messages.
* Minecraft 26.4: permission check uses `Permissions.COMMANDS_GAMEMASTER`, argument reading uses Minecraft's `StringArgument`.

## Configuration

`config/carpetplayerguard.properties` is created on first start. After editing, an OP runs `/carpetplayerguard reload`, which also refreshes tab completion for everyone online. Rule changes are picked up automatically too. `aliases` is the exception and needs a restart.

| OP command | Does |
| --- | --- |
| `/carpetplayerguard reload` | re-reads the config |
| `/carpetplayerguard regenerate confirm` | resets the config to defaults, keeping the old file as `carpetplayerguard.properties.bak` |

```properties
max-bots-per-player=3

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
```

A section is one part of the command starting at the subcommand. `attack interval 20` is 3 sections. Carpet's `sneak` is already continuous, so it needs only 1.

## Bot names

| Settings | Player `Steve` gets |
| --- | --- |
| defaults | `1_Steve`, `2_Steve`, `3_Steve` |
| `bot-prefix=Clanker_` | `Clanker_1_Steve`, `Clanker_2_Steve`, ... |
| `single-bot-mode=true` or `max-bots-per-player=1`, with `bot-prefix=Clanker_` | `Clanker_Steve` |
| the same, with no prefix | `1_Steve` |

Names are cut to Minecraft's 16 characters, so a long prefix leaves less of your name and players with similar names may share a bot. After changing either setting, bots using the old names can only be removed by an OP.

## Optional: skip the night without sleeping bots

Bots count as players who are not asleep. If you want the night to skip without them, add [Carpet Extra Extras](https://modrinth.com/mod/carpet-extra-extras) and run as OP:

```
/carpet setDefault carpetBotsSkipNight true
```

It is a separate mod by another author.

## Finding a lost bot

`/player <bot> find` prints its coordinates and makes it glow on your screen only. The glow needs the bot to be in your view distance; the coordinates always work.

## Auto remove

With `auto-remove-on-disconnect=true`, your bots are removed once you have been gone for `auto-remove-delay-seconds`. Rejoining cancels it. Pending removals are forgotten when the server restarts.

## Aliases

`aliases=bot,p` makes `/bot` and `/p` behave exactly like `/player`, with the same rules. Only the command name can be aliased, not subcommands.

## Build with GitHub Actions

Open the **Actions** tab, pick **Build**, press **Run workflow**, then download the jar from the run's artifacts.

## Things your friends will try

| Attempt | Result |
| --- | --- |
| `spawn at 0 ~ 0` | Blocked by the length limit, and by range if you raise the limit |
| `/execute positioned ... run player ...` (if they somehow have `/execute`) | Range is measured from their body |
| `/carpet:player`, aliases, odd spacing | Same checks: they hook Carpet's own permission methods |
| Spawn/kill spam to flick a contraption | Cooldown |
| Log off and leave a farm running | Removed if auto remove is on |
| `shadow` to leave an AFK copy behind | Not in the default whitelist |

## Things this does NOT stop

* A bot left running `attack continuous` or `use continuous` keeps going after its owner walks away, or logs off with auto remove disabled.
* A spawn/kill contraption still works, just slowly.
* `stop`, `move`, `attack` and friends work from any distance unless you add them to `range-commands`.
* A bot that wandered far away has to be visited before `kill` works (or ask an OP).
* Players whose names share the first 13 characters share bot names.
* Command blocks, functions and the console are not restricted.
* Anything outside `/player`, including other mods' own bot commands.

## No-mod alternative: the Scarpet script

[`scarpet/bot.sc`](scarpet/bot.sc) is for those who do not want to add a mod, or are on a version this mod is not built for. It only needs Carpet. Older versions may need changes; it has only been checked against the Carpet 26.4 docs and source.

### Install

1. Install Fabric and Carpet on the server.
2. Copy `scarpet/bot.sc` to `<world>/scripts/` (create the folder if missing).
3. As OP, or from the console without the `/`:

```
/carpet setDefault commandPlayer ops
/carpet setDefault commandScriptACE ops
/script load bot
```

4. Check with a non-OP account that `/bot 1 spawn` works and `/player` does not.

To update or after editing settings, replace the file and run `/script load bot` again. To remove it, run `/script unload bot` and delete the file.

### Usage

The number picks which of your bots you mean. With one bot each, it is always `1`.

| Command | Does |
| --- | --- |
| `/bot 1 spawn` | spawns your bot where you stand |
| `/bot 1 kill` | removes it (you must be near) |
| `/bot 1 find` | prints its coordinates and outlines it for you |
| `/bot 1 stop` | stops whatever it is doing |
| `/bot 1 move forward`, `move backward`, `move` | walks, or stops walking |
| `/bot 1 look north` (`south`, `east`, `west`) | turns |
| `/bot 1 jump` | jumps once |
| `/bot 1 sneak`, `unsneak`, `sprint`, `unsprint` | toggles sneaking or sprinting |
| `/bot 1 attack continuous` | holds attack |
| `/bot 1 attack interval 20` | attacks every 20 ticks (1 second) |
| `/bot 1 use continuous` | holds right click |

**Use the mod or the script, not both.** They need opposite `commandPlayer` settings: `0` for the mod, `ops` for the script.

Settings are the variables at the top of the file. To disable a command, put `//` in front of its line and run `/script load bot` again. Do not comment out the last entry (`find`); it has no comma, and the line above it does.

```
//    '<n> look north' -> ['act', 'look north'],
//    '<n> look south' -> ['act', 'look south'],
```

| | Mod | Script |
| --- | --- | --- |
| Command | the real `/player <bot> ...` | `/bot <number> ...` |
| Choosing commands | whitelist or blacklist in a config | comment out lines |
| Commands available | anything Carpet has, if allowed | only the ones written in the file |
| `spawn at ...` | blocked by the length limit | does not exist |
| Range check | spawn and kill by default, configurable | kill only (spawn is always where you stand) |
| Find | coordinates and a real glow | coordinates and a private outline |
| Max bots, single bot, prefix, auto remove | yes | yes |
| Aliases | yes | rename the file to rename the command |
| Operators | not restricted | `/bot` limits them too; they can use `/player` |
| Install | build a jar | copy one file |

## Side note: LuckPerms

If `/player` is broken for you and LuckPerms is installed, suspect that first: LuckPerms currently breaks Carpet's `/player`. It is not this mod being funny. Remove LuckPerms and test again before blaming anyone.

Related reports: [LuckPerms #3566](https://github.com/LuckPerms/LuckPerms/issues/3566) (old versions), and on 26.4 [Carpet #2240](https://github.com/gnembon/fabric-carpet/issues/2240), where Carpet breaks LuckPerms-gated commands for non-OPs.

## Requirements and build

* Minecraft 26.4, server side only
* Carpet 26.4 or later
* Build with JDK 25: `./gradlew build`

## License

[MIT](LICENSE)
