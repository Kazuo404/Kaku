# Manage the family

See which plugins of the family are running, read their commands in one place, diagnose them, reload them in the right order and know what happens when one does not start.

Chatalyst is one plugin of a family of nine: Kaku (the free core), Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi and Kazari. You do not have to learn nine sets of commands to look after them. **Kaku is the front desk**: one command, `/kaku`, shows what is installed and whether it is healthy, lists the commands of every plugin, diagnoses them and reloads them for you.

This page covers the family as a whole. Each plugin keeps its own page: [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html), [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html), [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html), [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html), [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html), [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) and [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/en/kazari.html).

## What the family is

| Plugin | What it carries | Folder |
|---|---|---|
| Kaku | The free core: the shared [storage](storage.md), the rank catalog, the family's texts and this front desk. | `plugins/Kaku/` |
| Chatalyst | The chat: formats, channels, the chat filter, private messages, mail and nicknames. | `plugins/Chatalyst/` |
| [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) | Staff moderation: [mutes, bans and warnings](https://kazuo404.github.io/Chatalyst-source/mamori/en/punishments.html), the [staff suite](https://kazuo404.github.io/Chatalyst-source/mamori/en/staff-suite.html) (`/staff`), [reports](https://kazuo404.github.io/Chatalyst-source/mamori/en/reports.html) and detection. | `plugins/Mamori/` |
| [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html) | Auction house, trade, balance top, gift boxes, rentals, the item store and Tebex. | `plugins/Ichiba/` |
| [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html) | The chat quiz, [giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html), scheduled events and live minigames. | `plugins/Matsuri/` |
| [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) | Everything the player sees: tab list, [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html), [tags and titles](https://kazuo404.github.io/Chatalyst-source/kanban/en/tags.html), scoreboard, MOTD, boss bar, action bar and [floating signs](https://kazuo404.github.io/Chatalyst-source/kanban/en/signs.html). | `plugins/Kanban/` |
| [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html) | The [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html). | `plugins/Mado/` |
| [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) | The [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html): chat bridge, account linking and ranks in Discord. | `plugins/Hashi/` |
| [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/en/kazari.html) | Free particle cosmetics: auras and trails. | `plugins/Kazari/` |

They are separate jars and each one asks only for Kaku. Install the ones you want. When the server finishes loading, Kaku writes one line in the console with the plugins that are running:

```text
Family: Chatalyst 2.0.0, Ichiba 2.0.0, Mado 2.0.0. Run /kaku.
```

## The `/kaku` command

| Command | What it does |
|---|---|
| `/kaku` or `/kaku status` | Lists every plugin of the family with its version and state. |
| `/kaku doctor [plugin]` | Diagnoses Kaku and every plugin, or only the one you name. |
| `/kaku help [plugin] [page]` | The commands of the whole family in one list. |
| `/kaku reload [all \| plugin]` | Reloads Kaku (with no word), one plugin or the whole family. |
| `/kaku storage [status \| import]` | The [shared storage](storage.md) and the YAML import. |

The plugin names are `kaku`, `chatalyst`, `mamori`, `ichiba`, `matsuri`, `kanban`, `mado`, `hashi` and `kazari`, and tab completion offers the ones you have. If you type one that is not installed, Kaku answers `No piece called foo. Available: ...` with the real list. Everything also works from the console.

### Permissions

| Permission | Default | What it allows |
|---|---|---|
| `kaku.admin` | op | All of `/kaku`. It includes `kaku.help`. |
| `kaku.help` | op | Only `/kaku help`. Players do not get it by default; you can grant it, for example to your helpers. |

Someone with only `kaku.help` who types `/kaku` sees the help. Any other subcommand answers `You don't have permission.`

### `/kaku status`

```text
✦ Kaku 2.0.0 · API 4 · 6 piece(s) of the family
 - Chatalyst 2.0.0 · running
 Features: 11 on · 27 off · /cht features lists them
 - Matsuri 2.0.0 · running
 Modules on: 1 · events
 - chatgames off · chatgames.yml · Chat_Games.Enabled: true turns it on
 - giveaway off · giveaway.yml · Giveaway.Enabled: true turns it on
 - live-events off · live-events.yml · Live_Events.Enabled: true turns it on
 - Ichiba 2.0.0 · running
 Modules on: 1 · market
 - rental off · rentals.yml · Rentals.Enabled: true turns it on
 - gifts off · gifts.yml · Gifts.Enabled: true turns it on
 - baltop off · config.yml · Balance_Top.Enabled: true turns it on
 - store off · store.yml · Store.Enabled: true turns it on
 - Mado 2.0.0 · running
 Web panel: listening on 127.0.0.1:8799
 - Kanban 2.0.0 · running
 Kanban: tab list, fancy nametags, titles (12)
 - Hashi 2.0.0 · running
 Discord bot: off (Discord.Enabled: false)
 Linked accounts: 0 · rank sync: off · link required: off
 Chatalyst: installed · without it the bot has no chat channels, sanctions or reports
 Storage: YAML · plugins/Chatalyst/data · server lobby
```

The exact lines depend on what you have installed. A plugin may add a short block under its own line: Chatalyst says how many features are on and off (`Features: 45 on · 8 off · /cht features lists them`), Mamori lists which of its parts are running, off or failed to start, Ichiba and Matsuri list the modules that are on and, for each one that is off, the file and setting that turn it on (out of the box almost everything is off), Kanban says what it is drawing, Hashi says whether the bot is connected, and Mado says whether the web panel is listening, off, or on but not listening.

### The states

| State | What it means | What to do |
|---|---|---|
| `running` | The plugin started and reports no problem. | Nothing. |
| `running with errors` | It started, but something inside it is broken. The line under it says what. | Run `/kaku doctor <plugin>` and read the console. |
| `running, but it does not report to /kaku` | It is a plugin of the family, but a version that does not join the front desk. It works, but `/kaku` cannot say more. | Update it to the same version as Kaku. |
| `did not start` | The plugin is installed but switched itself off. | Read the console from the very beginning: it says why. See [when a plugin does not start](#when-a-plugin-does-not-start). |

### `/kaku doctor`

The doctor asks every plugin to check itself and prints one section for each:

```text
✦ Family doctor
» Kaku
   ✓ Nothing to report.
» Chatalyst
   ! <what it found>
» Ichiba
   ✓ Nothing to report.
```

`/kaku doctor ichiba` checks only that plugin. If a plugin cannot run some of its checks, you read `Some checks could not run: <reason>` instead of a false "nothing to report". `/chatalyst doctor` is the same doctor. To test the Discord connection use `/hashi doctor`; `/chatalyst doctor discord` is just a shortcut for it and tells you so when Hashi is not installed.

### `/kaku help`

`/kaku help` lists the commands of every plugin, grouped by plugin, and only the ones **you** can use. A command that cannot work on this server is hidden too: `/baltop` without Vault, or the commands of a module that did not start. Clicking a command places it in your chat. When there are many, the list has pages:

```text
/kaku help
/kaku help 2
/kaku help ichiba
/kaku help ichiba 2
```

`/chatalyst help` and `/cht help` show this same list. It is no longer a list of Chatalyst only.

### Reloading

| Command | What it reloads |
|---|---|
| `/kaku reload` | Kaku only: its `config.yml` (the storage settings) and `ranks.yml`. |
| `/kaku reload <plugin>` | One plugin: `chatalyst`, `mamori`, `ichiba`, `matsuri`, `kanban`, `mado`, `hashi` or `kazari`. |
| `/kaku reload all` | The whole family, one plugin at a time. |
| `/chatalyst reload` | Chatalyst only. It ends by telling you that `/kaku reload all` reloads everything. |
| The "Reload configuration" button of the [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) | The whole family, like `/kaku reload all`. |

`/kaku reload all` goes plugin by plugin and **Mado is always the last**, because reloading it can restart the web server that carries the request. You get one line per plugin:

```text
 ✓ Kaku · reloaded in 12 ms
 ✓ Chatalyst · reloaded in 140 ms
 ✓ Ichiba · reloaded in 31 ms
 ✗ Matsuri · failed after 9 ms: <reason>
 - Mado · is not running
```

- `reloaded` worked.
- `failed after ... ms: <reason>` did not. The other plugins still reload.
- `has nothing to reload from here` and `is not running` are not errors.

Only one reload runs at a time. If you ask for another too soon, Kaku says `Another reload is still running; try again in a moment.`

> [!NOTE]
> If you changed `Panel.Port`, `Panel.Bind` or `Panel.Enabled` in Mado, the answer arrives first and the panel moves a second later: sign in again.

## When a plugin does not start

A plugin of the family can fail to start (a config file with a mistake, a missing library, a bug). The server keeps running and Kaku keeps working, so you can see what happened:

1. **Console.** The plugin writes the reason when it starts. Read the log from the very beginning, not from the end.
2. **`/kaku status`** shows `did not start` next to it.
3. **`/kaku doctor <plugin>`** lists what is wrong in its files.
4. Fix the cause and restart the server.

If Kaku itself cannot start, no plugin of the family starts. See [when Kaku does not start](storage.md#when-kaku-does-not-start).

The commands of a plugin that did not start do not exist. If someone types one that Kaku knows about, they read `<plugin> did not start, so <command> was not handled. Read the console from the very beginning to see why.`

### Your Tebex purchases are not lost

Tebex delivers a purchase by running a command in the console, such as `ichiba tebex ...`. If Ichiba is installed but did not start, nobody would answer that command and a paid purchase would be lost. Kaku prevents it:

- When the server finishes loading, Kaku answers the words `ichiba` and `chatalyst`, **only for the plugin that did not start** and only if no other plugin has taken the word. The console says so for each word:

  ```text
  /ichiba is not answered because Ichiba did not start: Kaku answers it so a purchase sent to it is saved instead of lost.
  ```

- A purchase delivery that arrives in the console (`ichiba tebex ...`, `ichiba store give ...` or the same with `chatalyst`) is **saved in the queue** of the shared storage. The console shows it in red and the online staff get the same warning:

  ```text
  The store is not running, so a purchase arrived with nowhere to go and was SAVED (not delivered): /ichiba tebex grant ... . It will be delivered when the store starts.
  ```

- When Ichiba starts, it delivers what is waiting, **once**. The same purchase arriving twice is stored once.
- Queries such as `ichiba store status` and anything a player types are not saved. They only get the `did not start` answer.
- If the purchase could not even be saved, the console says `The store is not running AND the purchase could NOT be saved ... It was NOT recorded: deliver it by hand.` Give that purchase to the player by hand.

What you do: fix the reason Ichiba did not start and restart. The saved purchases are delivered by themselves. Kaku gives the word back as soon as the plugin that owns it starts.

## Isolated modules

Ichiba and Matsuri are made of modules (the market, the store, Tebex, the quiz, the events...). Each one starts on its own. If one fails when it starts, **only that module is switched off** and the others keep running. A broken market does not stop the store, Tebex or the `/chatalyst` safety net through which purchases arrive.

When it happens:

- The console shows `Module '<name>' failed to start and was switched off (<reason>). The modules that started keep running.`
- `/kaku status` lists it under its plugin, as `! <module> did not start: <reason>`.
- `/kaku doctor <plugin>` reports it too.
- The commands of that module disappear from `/kaku help`.

Fix the reason (usually a file) and restart the server: a module that failed is tried again on the next start, not on a reload.

## What each person sees

The tab completion of `/chatalyst` shows each person only what they can use: a player sees the player commands, a moderator the moderation ones and an admin everything. `/kaku help` follows the same rule.

## After installing

Right after installing a plugin of the family, run `/kaku`. Every plugin you put in `plugins/` should say `running`. Then run `/kaku doctor` and read what it reports.