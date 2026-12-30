// bot.sc: the no-mod version of CarpetPlayerGuard.
// Put it in <world>/scripts/ and run /script load bot. After editing, run that again.
// As OP:  /carpet setDefault commandPlayer ops     (non-OPs must NOT have /player)
//         /carpet setDefault commandScriptACE ops  (the default)

// ---- settings ----
global_max_bots = 3;          // fake players per player
global_single_bot = false;    // true = one bot each, named <prefix><your name>. Also implied by max 1.
global_prefix = '';           // e.g. 'Clanker_' (up to 10 letters, digits, _). '' = none
global_range = 16;            // blocks, for kill. 0 = no limit
global_cooldown = 60;         // ticks between spawn/kill of the same bot (20 ticks = 1 second)
global_glow_seconds = 15;     // highlight length for find
global_auto_remove = false;   // remove bots after their owner disconnects
global_remove_after = 300;    // seconds

global_last = {};
global_due = {};

// Only what is listed under 'commands' exists. Put // in front of a line to disable it.
// Leave the LAST entry alone: it is the one without a comma.
__config() -> {
  'scope' -> 'global',
  'command_permission' -> 'all',
  'commands' -> {
    '<n> spawn' -> ['act', 'spawn'],
    '<n> kill' -> ['act', 'kill'],
    '<n> stop' -> ['act', 'stop'],
    '<n> jump' -> ['act', 'jump'],
    '<n> sneak' -> ['act', 'sneak'],
    '<n> unsneak' -> ['act', 'unsneak'],
    '<n> sprint' -> ['act', 'sprint'],
    '<n> unsprint' -> ['act', 'unsprint'],
    '<n> move forward' -> ['act', 'move forward'],
    '<n> move backward' -> ['act', 'move backward'],
    '<n> move' -> ['act', 'move'],
    '<n> look north' -> ['act', 'look north'],
    '<n> look south' -> ['act', 'look south'],
    '<n> look east' -> ['act', 'look east'],
    '<n> look west' -> ['act', 'look west'],
    '<n> attack continuous' -> ['act', 'attack continuous'],
    '<n> attack interval <ticks>' -> 'attack_every',
    '<n> use continuous' -> ['act', 'use continuous'],
    '<n> find' -> ['act', 'find']
  },
  'arguments' -> {
    'n' -> {'type' -> 'int', 'min' -> 1, 'max' -> 99, 'suggest' -> [1]},
    'ticks' -> {'type' -> 'int', 'min' -> 1, 'max' -> 72000, 'suggest' -> [20]}
  }
};

// ---- names ----
single() -> global_single_bot || global_max_bots == 1;
numbered() -> !single() || global_prefix == '';

bot_name(owner, n) -> (
  room = 16 - length(global_prefix) - if(numbered(), 3, 0);
  global_prefix + if(numbered(), n + '_', '') + slice(owner, 0, min(length(owner), room))
);

limit() -> if(single(), min(global_max_bots, 1), global_max_bots);

// ---- commands ----
// Scheduled calls run with commandScriptACE permission; direct command calls do not.
act(n, action) -> (schedule(0, 'perform', player(), n, action); null);
attack_every(n, ticks) -> act(n, 'attack interval ' + ticks);

where(e) -> (
  p = pos(e);
  str('%d %d %d in %s', floor(p:0), floor(p:1), floor(p:2), e ~ 'dimension')
);

perform(me, n, action) -> (
  if (single() && n != 1,
    print(me, 'One bot each. Yours is number 1. Greedy.');
    return()
  );
  name = bot_name(me ~ 'command_name', n);
  bot = player(name);

  if (bot && bot ~ 'player_type' != 'fake',
    print(me, 'That is a real human. Hands off.');
    return()
  );

  if (action == 'find',
    if (!bot,
      print(me, 'No bot called ' + name + ' is online.');
      return()
    );
    print(me, 'Found ' + name + ' loitering at ' + where(bot) + '.');
    highlight(me, name, global_glow_seconds * 20);
    return()
  );

  if (action == 'spawn' && n > limit(),
    print(me, 'You only get ' + limit() + ' bot(s). This is not an army.');
    return()
  );

  if (action == 'kill' && bot && global_range > 0,
    diff = pos(bot) - pos(me);
    if (bot ~ 'dimension' != me ~ 'dimension' || sqrt(reduce(diff, _a + _ * _, 0)) > global_range,
      print(me, 'Your arms are not that long. It is at ' + where(bot) + '.');
      return()
    )
  );

  if (action == 'spawn' || action == 'kill',
    if (has(global_last, name) && tick_time() - global_last:name < global_cooldown,
      print(me, 'Your bot is not a light switch. Wait a moment.');
      return()
    );
    global_last:name = tick_time()
  );

  result = run('player ' + name + ' ' + action);
  if (result:2, print(me, result:2))
);

// An outline only this player sees. Smooth with Carpet on the client, particles without it.
highlight(me, name, ticks_left) -> (
  bot = player(name);
  if (ticks_left <= 0 || !bot || !player(me ~ 'command_name'), return());
  if (bot ~ 'dimension' == me ~ 'dimension',
    draw_shape('box', 15,
      'from', [-0.4, 0, -0.4], 'to', [0.4, 1.9, 0.4],
      'follow', bot, 'player', me, 'color', 0x00FF00FF, 'seethrough', true)
  );
  schedule(10, 'highlight', me, name, ticks_left - 10)
);

// ---- auto remove ----
__on_player_disconnects(player, reason) -> (
  if (global_auto_remove && player ~ 'player_type' != 'fake',
    global_due:(player ~ 'command_name') = tick_time() + global_remove_after * 20
  )
);

__on_player_connects(player) -> delete(global_due, player ~ 'command_name');

__on_tick() -> (
  for (keys(global_due),
    owner = _;
    if (tick_time() >= global_due:owner,
      delete(global_due, owner);
      remove_bots(owner)
    )
  )
);

remove_bots(owner) -> (
  for (range(1, 100),
    name = bot_name(owner, _);
    n = _;
    bot = player(name);
    // Long names are cut short, so another online player may share this bot.
    if (bot && bot ~ 'player_type' == 'fake' &&
        !first(player('all'), _ ~ 'player_type' != 'fake' && bot_name(_ ~ 'command_name', n) == name),
      run('player ' + name + ' kill')
    )
  )
);
