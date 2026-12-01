# Compatibility & conflicts

Which servers and versions the Kaku family supports, how it shares the chat with other plugins, and how to solve command conflicts.

This page answers two questions: will the Kaku family of plugins run on my server, and how does it get along with the plugins I already have. Most servers need to change nothing. Read on if another plugin also formats chat or uses the same command names.

## Supported servers

| | Supported |
|---|---|
| Server software | Paper, Purpur and Folia ([see its limits](#folia)). Spigot is not supported. |
| Minecraft | 1.21.1 to 26.3. |
| Java | Java 21 for 1.21.1 to 1.21.11. Java 25 for 26.1 and newer. |
| Proxies | Velocity and BungeeCord, see [Proxy & Redis networks](network.md). |
| Bedrock players (Geyser) | Yes. Menus have no filler items and animated rank tags (in [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)) fall back to the plain tag. |

Every plugin of the family (Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi and Kazari) needs Kaku, the free core: download it from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest) and put it in `plugins/` next to them. If Kaku is missing, the server still loads each plugin, which says so in the console with the download link and turns itself off. No other plugin is required, and ProtocolLib is not used. On the first start Paper downloads a few libraries the family needs (the database drivers, for example), so the server needs internet for that download.

## Folia

Every plugin of the family is marked as Folia compatible. These are the tests behind that claim, run on real servers on 2026-10-31 with the release jar of Chatalyst from before the split, when it was still a single all-in-one plugin. Reports, mutes, freezes, vanish, kicks, bans, `/invsee`, `/tpto` and `/tphere` were part of that jar; today they belong to [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html), the staff moderation plugin:

| Server | What was tested | Result |
|---|---|---|
| Folia 1.21.11 build 14 | 45 of 55 features on, 4 players in separate regions: chat, mentions, private messages, channels, mail, reports, menus, mutes, freezes, vanish, kicks, bans, `/invsee`, cross-region `/tpto` and `/tphere`, `/cht reload` | All 44 checks passed, no errors in the console |
| Folia 26.2 build 7 (beta) | Startup, license check, `/cht doctor`, `/cht reload`, clean shutdown, with no players | No errors from Chatalyst |

Limits on Folia:

- Folia does not support scoreboard teams, so the classic [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html) of [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) stay off. Fancy nametags work, but the vanilla name shows behind them.
- The sidebar of [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) needs PacketEvents on Folia, because Folia has no scoreboard API.
- Not tested on Folia yet: MySQL, Redis, proxies, the Discord bot, Tebex, proximity voice and third-party integrations. The table above does not cover Mamori as a separate plugin, nor Ichiba, Matsuri, Kanban, Mado, Hashi or Kazari. Check that each plugin you use also supports Folia.

## How Chatalyst handles each message

Paper lets several plugins look at a chat message in order of priority. Chatalyst and its sister plugins work in these steps:

| Priority | What happens |
|---|---|
| LOWEST | Mutes stop the message; [rules](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/rules-engine.html) block or rewrite it. |
| LOW | The swear filter and anti-spam stop bad words, repeats and flooding; grammar assist fixes the text; the channel router sends the message to its channel. |
| NORMAL | The final format is built and sent to each player. |
| HIGH | Chat games of Matsuri read the finished message. |
| MONITOR | Mentions play their sound, and the log, the Discord bot and the web panel get a copy. Nothing is changed here. |

Plugins that only read chat (loggers, Discord bridges) work fine next to it. A plugin that cancels a message earlier, for example an anti-cheat or a login plugin, stops it before Chatalyst formats it, which is what you want.

## Other chat plugins

Use **one** plugin to format chat. If two plugins both format each message, the last one wins and the chat looks broken or doubled. If you move to Chatalyst, remove the old chat plugin, or turn its chat formatting off (for example remove EssentialsX Chat).

If you prefer to keep another plugin for the format, you can turn Chatalyst's formatting off in `plugins/Chatalyst/chat.yml` and keep its filters, channels and moderation:

```yaml
Chat:
  Enabled: false
```

With the format off, [channels](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/channels.html) still filter who reads what: a message sent to a channel with a shortcut, a channel command or a joined channel stays in that channel.

## Command conflicts

Two plugins sometimes register the same command, like `/msg` or `/nick`. Only one can answer.

- Chatalyst, Ichiba and Matsuri load before EssentialsX on purpose and take the commands they provide (Chatalyst: `/msg`, `/nick`, `/me`, `/afk`...). EssentialsX keeps all its other commands, and its own versions stay reachable as `/essentials:<command>`.
- Mail is `/inbox`, so it never clashes with EssentialsX `/mail`.
- On startup Chatalyst warns about commands that are answered by another plugin. If that is your choice, add the label to `Commands_Owned_Elsewhere` in `plugins/Chatalyst/config.yml` and the warning stops:

```yaml
Commands_Owned_Elsewhere: []
```

For example `Commands_Owned_Elsewhere: [trade]` when another plugin handles trading. `/kaku doctor` still lists them.

- Any command can always be reached with the name of its plugin in front, such as `/chatalyst:msg`.
- The [staff suite](https://kazuo404.github.io/Chatalyst-source/mamori/en/staff-suite.html) takes `/ban`, `/kick` and `/vanish` over from other plugins only while it is on (`Staff_Moderation.Command_Priority` in `plugins/Mamori/staff.yml`; the suite is part of [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html)).

## Hiding and blocking commands

| Tool | Setting | What it does |
|---|---|---|
| Tab-complete filter | `Tab_Complete` in `chat.yml` (on) | Hides commands players should not see, such as `/plugins` and `/version`, from tab completion. |
| Command blocker | `Command_Blocker` in `moderation.yml` (off) | Blocks commands completely, whichever plugin owns them. |

The command blocker ships with rules for server info, performance and world info commands:

```yaml
Command_Blocker:
  Enabled: false
  Bypass_Permission: chatalyst.bypass.blocker
  Blocked:
    # Server info (plugins / version). The regex also covers namespaces like /bukkit:plugins.
    - "regex:(?i)/(\\w+:)?(plugins|pl|version|ver|about|icanhasbukkit|help|\\?)(\\s.*)?"
    # Performance / system info that could reveal setup.
    - "regex:(?i)/(\\w+:)?(timings|tps|mspt|lag|gc|memory|entities|spark|health|sysinfo)(\\s.*)?"
    # World info.
    - "regex:(?i)/(\\w+:)?(seed|datapack)(\\s.*)?"
  # Blocked for EVERYONE in game, operators and the bypass permission included: these can
  # only be run from the server console. Same entry format as Blocked. Use it for what not
  # even staff should launch from inside (e.g. "stop", "reload", "op", "deop").
  Blocked_For_Everyone: []
```

## Plugins Chatalyst works with

LuckPerms, Vault, PlaceholderAPI, TAB, EssentialsX, WorldGuard, Parties, ItemsAdder, Nexo, dynmap, Simple Voice Chat, Plasmo Voice, PacketEvents and Lib's Disguises are detected automatically when present. See [Integrations](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/integrations.html).