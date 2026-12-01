# Configuration files

Where every Chatalyst setting lives, how the files are split by topic, and how to reload, check and repair your configuration safely.

> [!NOTE]
> Every plugin of the family keeps its settings in its own folder. What the whole family shares belongs to **Kaku**, the free core: `plugins/Kaku/config.yml` (the [storage](storage.md)) and `plugins/Kaku/ranks.yml` (the [rank catalog](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#the-rank-catalog)), reloaded with `/kaku reload`. The other plugins have their own folder and their own reload command (`plugins/Mamori/` and `/mamori reload`, `plugins/Ichiba/` and `/ichiba reload`...): see [Manage the family](family.md). The rest of this page covers **Chatalyst**, the chat plugin, in `plugins/Chatalyst/`.

Chatalyst keeps its settings in several small YAML files instead of one giant `config.yml`. Each file covers one topic (chat, moderation, players, network…), so you only open the file for the feature you are changing, and every option carries a comment explaining what it does.

All files live in `plugins/Chatalyst/`. They are created with commented defaults the first time the server starts, and new options are added automatically when you update the plugin.

## The files at a glance

| File | What it controls |
| --- | --- |
| `config.yml` | License key, update notices, per-group overrides, default language. The [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) is no longer here: it has its own file in `plugins/Mado/` |
| `chat.yml` | Chat format, channels, channel router, `/me`, `/say`, mentions, grammar, tab-complete hiding, restyled vanilla messages, unknown-command message, message replacements, server brand (F3) |
| `moderation.yml` | The chat moderation only: anti-spam, anti-bot, chat security, command blocker, the chat log and command cooldowns. Mutes, warning points, the [staff suite](https://kazuo404.github.io/Chatalyst-source/mamori/en/staff-suite.html), reports and the staff detection are [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html)'s, in `plugins/Mamori/` |
| `players.yml` | AFK, private messages, mail, nicknames, chat color, `/itemname`, newcomers, spy, [anonymous mode](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/anonymous.html), marriage, player profile |
| `bot.yml` | Automatic announcer and the [auto-response bot](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/auto-responses.html) |
| `network.yml` | Staff help requests, proxy bridge, network admin center, Redis |
| `integrations.yml` | External mutes, DiscordSRV bridge, voice chat, PacketEvents, scripting, custom variables, custom commands |
| `economy.yml` | `Trade_Plugins`: the announcement of the markets of other plugins (AuctionHouse, QuickShop...). The auction house and `/trade` are in Ichiba's `market.yml` |
| `itemname-adornos.yml` | Decorations for the item rename menu |
| `rules.yml` | The [rules engine](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/rules-engine.html) (anti-advertising, anti-caps…) |
| `swear.yml` | The [swear filter](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/chat-filter.html#swear-filter) |
| `messages.yml` | Join, quit, kick and death messages, and the message of the day (`/motd`) |
| `formats/` | One file per chat format (`chat.yml`, `spy.yml`…) |
| `lang/` | Every player-facing message, one file per language ([localization](localization.md)) |
| `protected-names.txt` | Shared list of names nobody may use as a nickname (kept up to date by the plugin) |

The audit logs go in `logs/`. Player data is kept by Kaku, which has its own `config.yml` in `plugins/Kaku/` (see [storage](storage.md)).

> [!NOTE]
> The [auction house and trade](https://kazuo404.github.io/Chatalyst-source/ichiba/en/market.html), [balance top](https://kazuo404.github.io/Chatalyst-source/ichiba/en/economy.html), [gift boxes](https://kazuo404.github.io/Chatalyst-source/ichiba/en/gifts.html) and [perk rentals](https://kazuo404.github.io/Chatalyst-source/ichiba/en/rentals.html) are part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html), a separate plugin of the family. Their files live in `plugins/Ichiba/` (`config.yml` with `Balance_Top`, `market.yml` with `Market` and `Trade`, `gifts.yml`, `rentals.yml` and `lang/`) and are reloaded with `/ichiba reload`, not with `/chatalyst reload`. A server updated from an older version may still have `gifts.yml`, `rentals.yml` and the `Balance_Top`, `Market` and `Trade` sections of `economy.yml` inside `plugins/Chatalyst/`: Chatalyst no longer reads them and does not delete them. Ichiba copied them to its own folder the first time it started, and `/cht doctor` points them out.

> [!NOTE]
> The **one-time item store** and **Tebex** (paid ranks, the `/ranks` storefront, the purchase celebrations) are part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html). Their files are `plugins/Ichiba/store.yml` and `plugins/Ichiba/tebex.yml`, reloaded with `/ichiba reload`, not with `/chatalyst reload`. A server updated from an older version may still have `store.yml` and the `Tebex` section of `integrations.yml` inside `plugins/Chatalyst/`: Chatalyst no longer reads them and does not delete them. Ichiba imported them the first time it started, and `/cht doctor` points them out. See [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#where-each-thing-lives).

> [!NOTE]
> The **rank catalog** (`Rank_Catalog`) belongs to Kaku: it lives in `plugins/Kaku/ranks.yml` and is reloaded with `/kaku reload`, not with `/chatalyst reload`. A server updated from an older version may still have the `Rank_Catalog` section in `integrations.yml`: Chatalyst no longer reads it and does not delete it. Kaku copied it the first time it started. See [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#the-rank-catalog).

> [!NOTE]
> [Giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html) (`/giveaway`, `/giveall` and `/streamgiveaway`) are part of [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html), the events plugin of the family. Their file is `plugins/Matsuri/giveaway.yml` and you reload it with `/matsuri reload`. A server updated from an older version may still have a `giveaway.yml` inside `plugins/Chatalyst/`: Chatalyst no longer reads it and does not delete it. Matsuri copied it to its own folder the first time it started.

> [!NOTE]
> The [chat quiz](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html#chat-quiz) and [scheduled events](https://kazuo404.github.io/Chatalyst-source/matsuri/en/events.html) are part of [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html), the events plugin of the family, along with the [live events](https://kazuo404.github.io/Chatalyst-source/matsuri/en/live-events.html). Their files live in `plugins/Matsuri/` (`config.yml`, `chatgames.yml`, `events.yml`, `live-events.yml` and `lang/`) and are reloaded with `/matsuri reload`, not with `/chatalyst reload`. A server updated from an older version may still have `chatgames.yml` and `events.yml` inside `plugins/Chatalyst/`: Chatalyst no longer reads them and does not delete them. Matsuri copied them to its own folder the first time it started.

> [!NOTE]
> The tab list, [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html) and [tags, titles & animated rank effects](https://kazuo404.github.io/Chatalyst-source/kanban/en/tags.html) are part of [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html). Their files live in `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` in `config.yml`, and `lang/`) and are reloaded with `/kanban reload`, not with `/chatalyst reload`. A server updated from an older version may still have `nametag.yml`, `tags.yml`, `tagfx.yml` and the `Tag` section of `players.yml` inside `plugins/Chatalyst/`: Chatalyst no longer reads them and does not delete them. Kanban copied them to its own folder the first time it started, and `/cht doctor` points them out. Kanban's other files (scoreboard, boss bar and action bar, server list MOTD, holograms, colored signs and resource pack) are listed in [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html#its-files).

> [!NOTE]
> The [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) is part of Hashi and the [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) is part of Mado, two more plugins of the family. Their settings live in `plugins/Hashi/config.yml` and `plugins/Mado/config.yml`, and you reload them with `/hashi reload` and `/mado reload`. Staff still sign in to the panel with `/chatalyst panel`.

> [!TIP]
> A section always lives in the same file. If you are unsure where an option is, search all the `.yml` files for its name: it appears in exactly one of them.

## config.yml

`config.yml` only keeps the core settings. This is the real file (comments shortened):

```yaml
License:
  Key: ""

Permissions_List:
  Grant_Command: "/lp group <group> permission set {permission} true"

Updates:
  Check: true
  Url: ""
  Notify_Admins: true
  Download_Url: ""

Groups:
  Enabled: true
  List: {}

Locale: en_US
Auto_Detect_Language: true

Commands_Owned_Elsewhere: []
```

The file also has `Config_Version`. The plugin uses it to add new options when you update: do not edit it.

> [!NOTE]
> The `Database` section is no longer in this file. The storage belongs to Kaku and its settings live in `plugins/Kaku/config.yml`; they are reloaded with `/kaku reload`, not with `/chatalyst reload`. A server updated from Chatalyst 1.0.0 may still have its old `Database` section here: Kaku copied it to its own file the first time it started, and since then Chatalyst ignores it and does not delete it. See [storage](storage.md#updating-from-chatalyst-100).

| Option | Default | What it does |
| --- | --- | --- |
| `License.Key` | `""` | Leave empty if you bought on BuiltByBit. Only for keys issued by the author (see [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html)) |
| `Permissions_List.Grant_Command` | LuckPerms command | What clicking a permission in `/chatalyst permissions` types into your chat. `{permission}` is the node |
| `Updates.Check` | `true` | Looks for a newer version on startup. `false` turns the check off. Nothing is downloaded |
| `Updates.Url` | `""` | Your own URL that returns the latest version as plain text (`1.2.0`) or JSON (`{"version":"1.2.0"}`). Empty uses BuiltByBit on BuiltByBit copies; other copies skip the check |
| `Updates.Notify_Admins` | `true` | Tells admins about a new version when they join |
| `Updates.Download_Url` | `""` | Optional link shown in the update notice |
| `Groups.Enabled` | `true` | Turns per-group overrides on or off |
| `Groups.List` | `{}` | Per-group tweaks keyed by the LuckPerms primary group (Vault as fallback) |
| `Locale` | `en_US` | Default language for the console, broadcasts and clients without a matching file |
| `Auto_Detect_Language` | `true` | Each player sees messages in their own client language |
| `Commands_Owned_Elsewhere` | `[]` | Command names you leave to another plugin on purpose, such as `msg` when another plugin handles private messages. The startup warning stops listing them; `/chatalyst doctor` still does |

### Per-group overrides

`Groups.List` lets a rank use a different chat format or a different anti-spam delay. Only listed groups are affected; everyone else uses the global settings.

```yaml
Groups:
  Enabled: true
  List:
    vip:
      Format: chat-vip          # formats/chat-vip.yml
      Chat_Delay_Seconds: 0     # no delay between messages
    default:
      Chat_Delay_Seconds: 3
```

`Format` applies only to channels that use the base chat format; staff or trade channels keep their own. `Chat_Delay_Seconds` replaces the [anti-spam](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/chat-filter.html#anti-spam) delay for that group.

## Reloading changes

Most changes apply with:

```text
/chatalyst reload
```

`/cht` is the short form of `/chatalyst`. The reload swaps the whole configuration at once, so a message sent during the reload uses either the old settings or the new ones, never a mix.

`/chatalyst reload` reloads Chatalyst only, and ends by telling you that `/kaku reload all` reloads the whole family (Kaku and every plugin that is running, Mado last). See [Manage the family](family.md#reloading).

This reload does not touch the storage. Its settings (`Database`) live in `plugins/Kaku/config.yml` and apply with `/kaku reload`; some of them need a full server restart (see [storage](storage.md#reload-and-restart)).

## Checking your configuration

| Command | What it does |
| --- | --- |
| `/chatalyst doctor` | The doctor of the whole family (the same as `/kaku doctor`): reads every file of every plugin and lists problems such as invalid materials, bad IDs, texts that are too long and missing values. See [Manage the family](family.md#kaku-doctor) |
| `/chatalyst doctor discord` | The same as `/hashi doctor`: asks Discord itself whether the bot has the permissions, role position and intents it needs. It needs Hashi installed |
| `/chatalyst features` | Lists which features are on and, for each one that is off, the exact option and file that turns it on |
| `/chatalyst permissions [category] [page]` | Lists every permission by category; clicking one fills in the grant command |

All of them need `chatalyst.admin` (op by default).

## Updating and self-repair

When you install a new version, Chatalyst adds the new options to your existing files and keeps your values and comments. You never have to delete a file to get a new setting.

If a file has a YAML syntax error (a missing quote, a bad indent), the plugin does not crash:

- For `config.yml` it saves your broken file as `config-broken-<date>.yml`, starts with default settings, recovers your license key so the server still starts, and prints the exact line with the problem in the console.
- For the other files it saves a copy as `<file>.broken-<date>.bak` and loads the default version of that file.

Fix the line in the backup, copy it back, and run `/chatalyst reload`.

> [!WARNING]
> Always keep a copy of your configuration before big edits. The automatic backup protects you from syntax errors, not from a value you changed by mistake.

## Optional features

Chatalyst is a chat plugin first. A fresh install turns on chat: formats, channels, mentions, private messages, chat filters, rules, join and quit messages, and the chat log. Everything else is an optional extra that ships off, so you only run what you use.

Run `/cht features` to see what is on and what is off. For each feature that is off, it shows the exact setting and file. Set it to `true`, then run `/cht reload`. Some features need a restart.

| Extra | Setting | File |
|---|---|---|
| AFK | `Afk.Enabled` | `players.yml` |
| Mail | `Mail.Enabled` | `players.yml` |
| Item rename | `Item_Name.Enabled` | `players.yml` |
| Player profile | `Profile.Enabled` | `players.yml` |
| Anonymous mode | `Anonymous.Enabled` | `players.yml` |
| Announcer | `Announcer.Enabled` | `bot.yml` |
| Auto responses | `Auto_Responses.Enabled` | `bot.yml` |
| Command blocker | `Command_Blocker.Enabled` | `moderation.yml` |
| Staff mentions | `Staff_Mentions.Enabled` | `network.yml` |
| Fancy joins | `Join.Fancy.Enabled` | `messages.yml` |
| Death effects | `Death.Effects.Enabled` | `messages.yml` |
| Scripting | `Scripting.Enabled` | `integrations.yml` |
| Web panel (Mado) | `Panel.Enabled` | `plugins/Mado/config.yml` |

Fancy joins, death effects and the web panel do not appear in `/cht features`: switch them on in the file shown in the table.

`/cht features` also lists the extras that were already off, such as proximity voice and scripting. Updating never changes these switches on a server that is already installed. It does not list the Discord bot, which is switched on in `plugins/Hashi/` (see `/hashi status`), nor the tab list, nametags, tags and titles, scoreboard, MOTD, boss bar or action bar, which are configured in `plugins/Kanban/`, nor the auction house, trade, balance top, gift boxes, perk rentals or the store, which are switched on in `plugins/Ichiba/`, nor the chat quiz and the giveaways, which are switched on in `plugins/Matsuri/`, nor the staff suite, reports, warning points and the staff detection, which are switched on in `plugins/Mamori/`: see [Turn on extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/features.html).

## Limits

- YAML is strict about indentation: use spaces, never tabs.
- Some texts come in pairs (`Message` / `Message_es`). Extra languages you add in `lang/` see the English side of those pairs; everything in `lang/` is fully translatable (see [localization](localization.md)).
- [Custom commands](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/custom-commands.html) apply with a reload, including new and removed ones.