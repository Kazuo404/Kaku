# Install in 5 minutes

Put Kaku, the free core, and the plugins of the family you want on your server, add the license of the paid ones and check that everything started.

> [!NOTE]
> Every plugin of the family runs on **Kaku**, the free core: install it first. Download `Kaku-<version>.jar` from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest) and put it in `plugins/`. It costs nothing, has no license and you install it once: every plugin of the family runs on the same Kaku.

This page installs the family: first Kaku, then the plugins you want. It uses Chatalyst, the chat plugin, as the example; every other plugin is added the same way. You only need access to your server files and the console.

## Before you start

| You need | Why |
|---|---|
| Kaku, the free core | Every plugin of the family runs on it and none starts without it. Download it from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest). |
| A Paper, Purpur or Folia server, Minecraft 1.21.1 to 26.3 | The family uses Paper features. It does not load on Spigot. |
| Java 21 (Minecraft 1.21.1 to 1.21.11) or Java 25 (26.1 and newer) | The same Java your server already needs. |
| Internet on the first start | Paper downloads a few libraries, and each paid plugin (Chatalyst, Ichiba, Matsuri and Mamori) checks its BuiltByBit purchase when the server starts. See [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html). |

## Step 1: add the jars

1. Stop the server. Copying a jar into a running server can leave it half written.
2. Download `Kaku-<version>.jar` from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest) and put it in the `plugins/` folder. If Kaku is already there from another plugin of the family, skip this.
3. Put the jars of the plugins you want in the same `plugins/` folder, for example `Chatalyst-<version>.jar`. The full list is in [Other plugins of the family](#other-plugins-of-the-family).
4. Start the server once. Each plugin creates its own folder with all its files: `plugins/Kaku/`, `plugins/Chatalyst/` and so on.

> [!WARNING]
> Without Kaku, no plugin of the family starts. The server still loads each one, and the plugin itself writes a notice to the console that says Kaku is missing and where to download it, then turns itself off. None of its commands are registered until it starts. Add `Kaku-<version>.jar` and restart. See [Common problems](troubleshooting.md) for the exact notice.

> [!NOTE]
> Do you sell ranks or items with Tebex? The [store and Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html) are part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html), not of Chatalyst: put `Ichiba-<version>.jar` in `plugins/` too. Chatalyst is not needed for them.

> [!NOTE]
> On the first start Paper downloads a few libraries: a script engine for Chatalyst and the SQLite and MySQL drivers for Kaku. The server needs internet access for that one download. The storage settings are in `plugins/Kaku/config.yml`, not in Chatalyst's folder: see [Storage & database](storage.md).

## Step 2: the license (paid plugins only)

Chatalyst, Ichiba, Matsuri and Mamori are paid, and each one has its own license. Kaku, Kanban, Kazari, Mado and Hashi are free and have no license: skip this step for them.

Bought on BuiltByBit? There is nothing to do: leave `License.Key` empty. Each paid plugin checks your purchase with BuiltByBit when the server starts.

If the author gave you a personal key, open the `config.yml` of the plugin it was issued for (`plugins/Chatalyst/config.yml`, `plugins/Ichiba/config.yml`, `plugins/Matsuri/config.yml` or `plugins/Mamori/config.yml`), paste it between the quotes and restart. A key only unlocks its own plugin:

```yaml
License:
  Key: ""
```

The same key works on every server you run, including test servers. See [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html) and [what counts as your network](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html#what-counts-as-your-network).

## Step 3: restart and check

Restart the server and look at the console. You should see the Kaku banner first and then the banner of each plugin you added, with no red errors. If you added Chatalyst, join and type something in chat: it already uses the Chatalyst format.

A few commands help you check everything is right:

| Command | What it tells you |
|---|---|
| `/kaku` | Which plugins of the family are installed and whether each one is `running`. Run it first. See [Manage the family](family.md). |
| `/kaku doctor` | Asks every plugin of the family to check itself and points at mistakes. |
| `/cht features` | With Chatalyst: lists which of its features are on and how to turn the rest on. |

`/kaku` and `/kaku doctor` need `kaku.admin`. `/cht` is the short form of `/chatalyst`, and `/cht features` needs `chatalyst.admin` (operators have both). If a plugin says `did not start`, read the console from the very beginning: it says why.

## Optional plugins

Besides Kaku, no plugin of the family needs another plugin. If you already use these plugins, the family detects them on startup and uses them automatically:

| Plugin | What it adds |
|---|---|
| LuckPerms | Rank prefix, suffix, group and rank color in chat. |
| PlaceholderAPI | `%placeholders%` from other plugins inside your formats. The default format uses `%luckperms_prefix%`. |
| Vault | Money in the chat hover and in [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html)'s market. |
| TAB | Nicknames and Chatalyst placeholders in the tab list. |

See [Integrations](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/integrations.html) for the full list.

## Other plugins of the family

The family has nine plugins, each one a separate jar with its own folder: Kaku, Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi and Kazari. Each one asks only for Kaku, and none of them requires another, so you add only the ones you want:

| Jar | Adds | Its folder |
|---|---|---|
| `Chatalyst-<version>.jar` | The chat: [formats](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/formats.html), [channels](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/channels.html), [mentions](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/mentions.html), [private messages](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/private-messages.html), the [chat filter](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/chat-filter.html) and [nicknames](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/nicknames.html). See [What is Chatalyst](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/overview.html) | `plugins/Chatalyst/` (reload with `/chatalyst reload`) |
| `Mamori-<version>.jar` | Staff moderation: [mutes, bans and warning points](https://kazuo404.github.io/Chatalyst-source/mamori/en/punishments.html), the [staff suite](https://kazuo404.github.io/Chatalyst-source/mamori/en/staff-suite.html) (`/staff`, freeze, vanish), [reports](https://kazuo404.github.io/Chatalyst-source/mamori/en/reports.html) and detection. Chatalyst has none of these: without Mamori there is no `/ban`, `/mute` or `/staff`. See [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) | `plugins/Mamori/` (reload with `/mamori reload`) |
| `Ichiba-<version>.jar` | [Auction house and trade](https://kazuo404.github.io/Chatalyst-source/ichiba/en/market.html), [balance top](https://kazuo404.github.io/Chatalyst-source/ichiba/en/economy.html), [gift boxes](https://kazuo404.github.io/Chatalyst-source/ichiba/en/gifts.html), [perk rentals](https://kazuo404.github.io/Chatalyst-source/ichiba/en/rentals.html) and the [item store and Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html). See [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html) | `plugins/Ichiba/` (reload with `/ichiba reload`) |
| `Matsuri-<version>.jar` | [Chat quiz](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html#chat-quiz), [giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html) and [scheduled events](https://kazuo404.github.io/Chatalyst-source/matsuri/en/events.html). See [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html) | `plugins/Matsuri/` (reload with `/matsuri reload`) |
| `Kanban-<version>.jar` | What players see: the tab list, [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html), [tags and titles](https://kazuo404.github.io/Chatalyst-source/kanban/en/tags.html) and [floating signs](https://kazuo404.github.io/Chatalyst-source/kanban/en/signs.html). See [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) | `plugins/Kanban/` (reload with `/kanban reload`) |
| `Mado-<version>.jar` | The [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html), to run the server from a browser. Mamori is where its sanctions and reports come from, and Chatalyst its chat. Staff get the sign-in code with `/mado panel`, or with `/chatalyst panel` when Chatalyst is installed. See [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html) | `plugins/Mado/` (reload with `/mado reload`) |
| `Hashi-<version>.jar` | The [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html): chat bridge, account linking and ranks in Discord | `plugins/Hashi/` (reload with `/hashi reload`) |
| `Kazari-<version>.jar` | Free [particle cosmetics](https://kazuo404.github.io/Chatalyst-source/kazari/en/kazari.html): auras and trails | `plugins/Kazari/` (reload with `/kazari reload`) |

Put them in `plugins/` next to Kaku and restart. Each one prints its own banner after Kaku's. If you are updating from an older Chatalyst that already had these features, they copy your settings the first time they start: see [Updating](upgrading.md#moving-features-to-other-plugins-of-the-family).

> [!TIP]
> No PlaceholderAPI? Open `plugins/Chatalyst/formats/chat.yml`, change `%luckperms_prefix%` to `{player_prefix}` and `%luckperms_suffix%` to `{player_suffix}`. That reads the rank straight from LuckPerms or Vault.

## Next step

Your chat already works. Continue with [Your first chat](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/first-chat.html) to make it look the way you want.