# Privacy

What the paid plugins of the Kaku family send outside your server, who receives it, how long it is kept and how to ask for it to be deleted.

This page covers the data that reaches the author or BuiltByBit because of your license. It does not cover what your own server stores about your players. That data stays on your server and you decide what to keep. See [Spy & logs](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/spying.html) and [Storage & database](storage.md).

The license check described below belongs to the paid plugins: Chatalyst, Ichiba, Matsuri and Mamori. Each one has its own license and reads its own `License.Key` in its `config.yml` (`plugins/Chatalyst/config.yml`, `plugins/Ichiba/config.yml`, `plugins/Matsuri/config.yml` or `plugins/Mamori/config.yml`). The update check is only in Chatalyst. Kaku, Kanban, Kazari, Mado and Hashi are free, have neither and send nothing to the author. See [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html). The optional connections to other services are listed [further down](#connections-made-by-optional-features).

## Who is responsible

Chatalyst and the rest of the Kaku family are made by DevKazuo. For any privacy question or request, open a ticket on the [Kazuo Community Discord](https://discord.gg/uWTNeBmMT3).

## Bought on BuiltByBit

Nothing is sent to the author. Your server contacts only BuiltByBit:

- **License check:** once at startup, with the resource id and your BuiltByBit member id. Each paid plugin checks its own resource.
- **Update check (Chatalyst only):** at startup, if `Updates.Check` is `true`. It asks BuiltByBit for the latest version, or your own address if you set `Updates.Url`. Set `Updates.Check` to `false` in `plugins/Chatalyst/config.yml` to turn it off.

BuiltByBit handles these requests under its own privacy policy. Each paid plugin keeps the last signed answer on your server so it can start during a BuiltByBit outage.

## Keys issued by the author

If you use a key from the author in a paid plugin, that plugin contacts the author's license service on startup, every 6 hours and once a day. This service runs on Cloudflare and posts notices to a private Discord channel.

| Data | Why |
|---|---|
| The full license key (its id, the buyer name and the Discord id are read from it) | Check that the key is valid and tell which license is in use |
| Random install id | Tell installs apart |
| Server IP and port, plus the approximate location (city, region, country) and network provider that Cloudflare derives from that IP | Detect a shared or leaked key |
| Server, plugin and Java versions, operating system, CPU cores and memory limit | Support, and identify the copy |
| Online mode, player count, player limit and MOTD | Tell servers apart |

Player names, player IPs, chat messages and your server files are never sent.

## How long it is kept

| Where | What | Kept for |
|---|---|---|
| License service | Install records for a key | Removed 30 days after an install was last seen, 50 installs per key at most |
| License service | Key record (buyer, key id, issue date, Discord id) | While the key exists |
| License service | Hourly notice counters | 2 hours |
| Private Discord channel | Install, startup and activity notices | Deleted automatically after 30 days |
| Private Discord channel | Alerts about revoked keys, shared keys and modified jars | Deleted automatically after 1 year |
| Private Discord channel | Records of issued licenses | While the license exists |
| Support | Ticket transcripts in a private staff channel | Deleted automatically after 1 year |

## Connections made by optional features

Some features that ship off contact other services once you turn them on. This applies to every copy:

| Feature | Who your server contacts |
|---|---|
| [Anonymous mode](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/anonymous.html) | Mojang, to download the skins of the disguise accounts. |
| [Web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) (Mado) with `Panel.Textures.Download: true` | Mojang, to download the Minecraft client once for its textures. |
| [Web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) (Mado) | Mojang's texture server (textures.minecraft.net), to show the skin of a player. |
| [Web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) (Mado) with `Panel.Discord_OAuth` filled in | Discord, for the "Sign in with Discord" button. |
| [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) | Discord. Some of its messages use player head pictures from mc-heads.net. |
| [Holograms](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) (Kanban) with an image from a web address | That address, to download the picture. Addresses on private networks are refused. |

## Modified jars

If the integrity check of a paid plugin fails, the plugin tries once to notify the license service before refusing to start. The notice carries whatever its `License.Key` holds, plus the same server details listed above. It is kept only when that key is valid. Without a valid key it is discarded.

## Your options

Use a BuiltByBit copy if you want no contact with the author. To see or delete what is stored about your key or your tickets, open a ticket. We may keep what is needed to tell whether a key was revoked or to handle a dispute.

Using Discord, BuiltByBit or Cloudflare is also subject to their own privacy policies.