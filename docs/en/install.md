# Install in 5 minutes

Put Chatalyst and its free core, Kaku, on your server, check the license and that it started.

> [!NOTE]
> Chatalyst needs **Kaku**, the free core. Download `Kaku.jar` from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest) and put it in `plugins/` next to Chatalyst. It costs nothing and you install it once: every plugin of the family runs on the same Kaku.

This page takes you from the downloaded jars to a working chat. You only need access to your server files and the console.

## Before you start

| You need | Why |
|---|---|
| Kaku, the free core | Chatalyst runs on it and does not start without it. Download it from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest). |
| A Paper, Purpur or Folia server, Minecraft 1.21.1 to 26.3 | Chatalyst uses Paper features. It does not load on Spigot. |
| Java 21 (Minecraft 1.21.1 to 1.21.11) or Java 25 (26.1 and newer) | The same Java your server already needs. |
| Internet on the first start | Your BuiltByBit purchase is the license; Chatalyst checks it with BuiltByBit when the server starts. See [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html). |

## Step 1: add the jars

1. Stop the server. Copying a jar into a running server can leave it half written.
2. Download `Kaku.jar` from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest) and put it in the `plugins/` folder. If Kaku is already there from another plugin of the family, skip this.
3. Put `Chatalyst-<version>.jar` in the same `plugins/` folder.
4. Start the server once. Chatalyst creates the folder `plugins/Chatalyst/` with all its files.

> [!WARNING]
> Without Kaku, Chatalyst does not start. The server still loads it, and Chatalyst itself writes a notice to the console that says Kaku is missing and where to download it, then turns itself off. None of its commands are registered until it starts. Add `Kaku.jar` and restart. See [Common problems](troubleshooting.md) for the exact notice.

> [!NOTE]
> Do you sell ranks or items with Tebex? The [store and Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html) are part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html), not of Chatalyst: put `Ichiba-<version>.jar` in `plugins/` too. Chatalyst is not needed for them.

> [!NOTE]
> On the first start Paper downloads a few libraries: a script engine for Chatalyst and the SQLite and MySQL drivers for Kaku. The server needs internet access for that one download. The storage settings are in `plugins/Kaku/config.yml`, not in Chatalyst's folder: see [Storage & database](storage.md).

## Step 2: the license

Bought on BuiltByBit? There is nothing to do: leave `License.Key` empty. Chatalyst checks your purchase with BuiltByBit when the server starts.

If the author gave you a personal key, open `plugins/Chatalyst/config.yml` and paste it between the quotes:

```yaml
License:
  Key: ""
```

The same key works on every server you run, including test servers. See [what counts as your network](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html#what-counts-as-your-network).

## Step 3: restart and check

Restart the server and look at the console. You should see the Kaku banner first and then the Chatalyst banner, with no red errors. Then join and type something in chat: it already uses the Chatalyst format.

A few commands help you check everything is right:

| Command | What it tells you |
|---|---|
| `/kaku` | Which plugins of the family are installed and whether each one is `running`. Run it first. See [Manage the family](family.md). |
| `/cht doctor` | Checks the configuration of the whole family and points at mistakes, with the exact line. |
| `/cht features` | Lists which features are on and how to turn the rest on. |

`/cht` is the short form of `/chatalyst`. `/cht doctor` and `/cht features` need `chatalyst.admin` and `/kaku` needs `kaku.admin` (operators have both). If a plugin says `did not start`, read the console from the very beginning: it says why.

## Optional plugins

Besides Kaku, Chatalyst needs no other plugin. If you already use these plugins, it detects them on startup and uses them automatically:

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