# Common problems

The problems server owners run into most often, why they happen and how to fix each one.

Something not working as expected? Find the symptom below. Each entry says why it happens and what to change. If yours is not here, run `/cht doctor` first: it checks your configuration and shows the exact line of any mistake.

## Chatalyst does not start and the console names Kaku

Chatalyst runs on Kaku, the free core. When Kaku is missing, the server still loads Chatalyst, and Chatalyst itself writes this notice to the console and turns itself off:

```text
==============================================================
 Chatalyst did not start.
 Kaku is not installed.

 Chatalyst needs Kaku, the free core the whole family runs on.
 Download the latest Kaku jar (Kaku-<version>.jar): https://kazuo404.github.io/Chatalyst-source/en/install.html
 Put it in your plugins folder, next to Chatalyst, and restart the server.
==============================================================
```

Download `Kaku-<version>.jar` from the [latest release](https://github.com/Kazuo404/Kaku/releases/latest), put it in `plugins/` next to Chatalyst and restart.

- If the second line says `Kaku is installed but did not start: see its own lines above.`, Kaku is there but failed: read Kaku's own lines higher up in the console (see [Kaku did NOT start](#kaku-did-not-start)).
- If the second line says `The installed Kaku is from an older download than this plugin.`, or Kaku's own lines say a plugin `is from an older download than this Kaku and will not start with it`, update the jar it names: every jar of the family is updated together.
- [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html), [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html), [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html), [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html), [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html), [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) and [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/en/kazari.html) write the same notice with their own name when they are installed without Kaku.
- While a plugin of the family is off because of this, none of its commands are registered: typing them answers as an unknown command. They come back once Kaku is installed and the server restarts.

## Kaku did NOT start

Kaku owns the [storage](storage.md) the whole family uses. If it cannot open it, Kaku writes this block to the console and turns itself off, and **no other plugin of the family starts either** (Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi, Kazari):

```text
Kaku did NOT start.
Kaku could not open its storage (MYSQL, data folder ...): ...
```

The line after it gives the reason. The database password is never shown. The other plugins then say `Kaku is installed but did not start: see its own lines above.` and write nothing. Nothing is changed in your data while Kaku refuses to start. The usual causes:

- **MySQL is down, or the connection values are wrong.** Check that the database is running and that `Host`, `Port`, `User` and `Password` are right in `plugins/Kaku/config.yml`, then restart.
- **`plugins/Kaku/config.yml` has a YAML mistake.** The message names the problem. Fix the line and restart.
- **You deleted `plugins/Kaku/config.yml` and your old Chatalyst copy says MySQL or SQLite.** Kaku does not start on empty YAML files, because that would hide your real data. Restore `plugins/Kaku/config.yml` from your backup, or delete `plugins/Kaku/.imported-from-chatalyst` and restart to import the Chatalyst copy again.
- **You installed Kaku but kept Chatalyst 1.0.0.** The message starts with `Chatalyst 1.0.0 is installed, and it is the all-in-one version from before Kaku`. That Chatalyst keeps its own storage, and Kaku will not open the same data at the same time. Chatalyst 1.0.0 keeps working on its own. To use Kaku and the plugins that need it, update Chatalyst to the version that runs on Kaku: it brings your settings and data along by itself.
- **`plugins/Chatalyst/config.yml` cannot be read on the first import after updating.** The message ends with `Repair that file, or create plugins/Kaku/config.yml yourself with the right Database section, and restart.` Do exactly that. Kaku leaves `plugins/Kaku/.chatalyst-import-pending` and imports when you restart with the file fixed.

See [Storage & database](storage.md#when-kaku-does-not-start) and [Updating](upgrading.md#updating-from-chatalyst-100-the-storage-moves-to-kaku).

## `/kaku` says a plugin "did not start"

Kaku is running, but one plugin of the family switched itself off. Run `/kaku` to see which, then:

1. Read the console **from the very beginning** of the log. The plugin wrote the reason when it started (a config file with a mistake, a missing library, a database it could not reach).
2. Run `/kaku doctor <plugin>` to see what is wrong in its files.
3. Fix it and restart the server.

Its commands do not exist while it is off. If the plugin is Ichiba, your Tebex purchases are saved in the meantime and delivered when it starts: see [Manage the family](family.md#your-tebex-purchases-are-not-lost). If you see `The purchase could NOT be saved`, give that purchase to the player by hand.

## One module did not start but the plugin did

In Ichiba and Matsuri, a module that fails when it starts is switched off alone and the rest keep running. The console says `Module '<name>' failed to start and was switched off (<reason>)`, `/kaku status` lists it under the plugin as `! <module> did not start: <reason>`, and its commands disappear from `/kaku help`. Fix the reason (usually its file) and restart: a failed module is tried again on the next start. See [isolated modules](family.md#isolated-modules).

## I do not know what is wrong

Run `/kaku doctor`. It asks Kaku and every plugin of the family to check themselves and prints one section for each (`/cht doctor` is the same). `/kaku doctor <plugin>` checks only one. A line `Some checks could not run: <reason>` means that plugin could not finish its checks, so do not read it as "all fine". See [Manage the family](family.md#kaku-doctor).

## Chat looks like vanilla or like another plugin

Another chat plugin is formatting the chat after Chatalyst, or Chatalyst formatting is off.

1. Check `Chat.Enabled: true` in `chat.yml`.
2. Use only one plugin that formats chat. If you keep EssentialsX Chat or a similar plugin, remove it or turn its formatting off.

See [Compatibility & conflicts](compatibility.md#other-chat-plugins) for the details.

## /msg says private messages are disabled

The owner switch is off. Set it back in `players.yml` and reload:

```yaml
Private_Messages:
  Enabled: true
```

Mail (`/inbox`) is a separate system and has its own switch.

## /msg cannot find a player on another server

Private messages cross servers only with `Proxy.Enabled: true` in `network.yml`, a working [network](network.md) and this version on every server. A vanished player also answers as not online.

## The party or region channel is missing

A channel that cannot work is not loaded. `party` needs the Parties plugin (or the plugin named in its `Party:` field) and `region` needs WorldGuard or a chat region made with `/cht region add`. The console says why. See [Channels](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/channels.html).

## Clicking a name suggests /inbox instead of /msg

With [mail](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/mail.html) on, the click follows `Chat.Name_Click_Prefer` in `chat.yml`. Set it to `msg` and run `/cht reload`.

## The colors are not the ones in this wiki

Updating keeps your files, so a server installed before 1.0.1 keeps its old colors. See [Updating](upgrading.md#updating-to-101).

## Ranks show no prefix or no color

- The default format uses `%luckperms_prefix%`, which needs PlaceholderAPI with the LuckPerms expansion. Without PlaceholderAPI, change it to `{player_prefix}` in `formats/chat.yml`.
- `{rank_color}` takes the first color of the prefix. Give your LuckPerms prefix a color, for example `&c[OWNER]`. Both `&` codes and MiniMessage work.

## A command answers with another plugin's message

Two plugins registered the same command and the other one won. On startup Chatalyst warns about commands "answered by another plugin". Decide which plugin should own each command:

- To let the other plugin keep it and stop the warning, add the label to `Commands_Owned_Elsewhere` in `config.yml`.
- To make Chatalyst answer, remove or disable the command in the other plugin. Chatalyst's version is always reachable as `/chatalyst:<command>`.

See [Compatibility & conflicts](compatibility.md#command-conflicts).

## The delete-message [x] does nothing

Deleting works for lines that Paper delivered as signed chat. A line that arrived without a usable signature, or as a system message (for example one sent by another plugin), cannot be removed from players' screens. Mutes and the anti-spam still work; `/clearchat` is the fallback.

## Players see every command when typing /

Since Minecraft 1.13 the game builds that list on the player's side, so no plugin can require a minimum number of letters. Chatalyst already hides commands players have no permission for, plus plugin-info commands, with the tab-complete filter (`Tab_Complete` in `chat.yml`).

## No name above players' heads

The vanilla name is hidden (by TAB or by the fancy nametag) but the fancy nametag is not running. Nametags are drawn by [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html): check it is installed and that `Nametag.Fancy.Enabled: true` in `plugins/Kanban/nametag.yml`. It is a different setting from the classic `Nametag.Enabled`. See [Tab list & nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html).

## Discord messages do not reach the game

The bot is the [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) plugin, so check that it is installed and look at its settings in `plugins/Hashi/config.yml` (not in Chatalyst's `integrations.yml`): `Discord.Enabled: true`, the bot token, guild and channel ids, and that **Message Content Intent** is turned on in the Discord developer portal. Then run `/hashi reload` and `/hashi doctor`. See [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html).

## The config broke but the server started

That is on purpose. When a YAML file cannot be read, Chatalyst saves a copy as `config-broken-<date>.yml`, keeps your license key, starts with a clean file and prints the exact line of the error. Fix the copy, paste your changes back and run `/cht doctor`.

## A feature does nothing

Most extras ship off. Run `/cht features`: it lists what is off and the exact setting to change. See [Turn on extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/features.html).

## The web panel does not open

The panel is the [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html) plugin, so check these in order:

1. **Is Mado installed?** `/chatalyst panel` answers "There is no web panel on this server" when it is not. Put `Mado-<version>.jar` in `plugins/` next to Kaku and restart.
2. **Is it on?** `Panel.Enabled` is `false` out of the box. Set it to `true` in `plugins/Mado/config.yml` (not in Chatalyst's `config.yml`) and run `/mado reload`. The Mado banner shows `Panel: listening on ...` when it is running.
3. **Is the port free?** If another program uses it, the console says `[Panel] Could not start on 127.0.0.1:8765 (...). Is the port in use? The panel stays off.` Change `Panel.Port` and run `/mado reload`.
4. **Are you opening the right address?** With `Bind: "127.0.0.1"` the panel only answers on the server machine. See [Opening it to your staff](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html#opening-it-to-your-staff).
5. **Did Kaku start?** If the console names Kaku, Mado turned itself off: see [the first problem on this page](#chatalyst-does-not-start-and-the-console-names-kaku).

If you updated from an older Chatalyst and the panel settings did not come over, look for `Imported what you had set up for the web panel` in the console and for the marks in `plugins/Mado/`: see [Updating](upgrading.md#the-web-panel-now-belongs-to-mado).

## I changed Market (or Rank_Catalog) in plugins/Chatalyst and nothing happens

These sections moved to other plugins of the family, and what stays in `plugins/Chatalyst/` after updating is an old copy that Chatalyst no longer reads. Nothing is deleted by itself, so it is still there, but editing it changes nothing.

| You edited, in `plugins/Chatalyst/` | Now it is edited in | Reload with |
|---|---|---|
| `Market` or `Trade` in `economy.yml` | `plugins/Ichiba/market.yml` | `/ichiba reload` |
| `Rank_Catalog` in `integrations.yml` | `plugins/Kaku/ranks.yml` | `/kaku reload` |
| `store.yml`, or `Tebex` in `integrations.yml` | `plugins/Ichiba/store.yml`, `plugins/Ichiba/tebex.yml` | `/ichiba reload` |
| `gifts.yml`, `rentals.yml`, `Balance_Top` | `plugins/Ichiba/` | `/ichiba reload` |
| `chatgames.yml`, `events.yml`, `giveaway.yml` | `plugins/Matsuri/` | `/matsuri reload` |
| `nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` in `players.yml` | `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` in `config.yml`) | `/kanban reload` |
| `Panel` in `config.yml`, `panel-audit.log` | `plugins/Mado/config.yml`, `plugins/Mado/panel-audit.log` | `/mado reload` |
| `Discord` in `integrations.yml` | `Discord` in `plugins/Hashi/config.yml` | `/hashi reload` |

`/cht doctor` tells you which old copies are still there, in one note that starts with `Left over from before the family split...` and names each file and the plugin that owns it now. Make your change in the new file and reload it. If the plugin is not installed yet (`/ah` does not exist, for example), add its jar next to Kaku: see [Updating](upgrading.md#moving-features-to-other-plugins-of-the-family). `Trade_Plugins` is the one thing of `economy.yml` that stays in Chatalyst.

## Tebex says it ran the command but nothing arrived

Tebex counts a command as done the moment it sends it and never sends it again, so look in the **console** at the time of the purchase. Chatalyst and Ichiba never drop a delivery in silence:

| Console says | What it means | What to do |
|---|---|---|
| `No store is running, so a purchase arrived with nowhere to go and was SAVED (not delivered): ...` (or `The store is not running, so ...` when Chatalyst is not installed) | The delivery reached the server but no store was running (Ichiba is not installed, or its store did not start). It is **saved**, not lost. | Install `Ichiba-<version>.jar` next to Kaku, or fix whatever stopped it, and restart. At startup the console says `Shop bridge queue: N of M parked purchase(s) handled at startup.` and the buyer gets it. |
| `... paid purchase(s) are still parked and NOT delivered` (SEVERE) | The store is running but `Store.Enabled` (goods) or `Tebex.Enabled` (ranks) is `false`, so the purchase waits. | Turn it on in `plugins/Ichiba/store.yml` or `tebex.yml`, then `/ichiba reload` or restart. |
| `... AND the purchase could NOT be saved ... It was NOT recorded: deliver it by hand.` | There was no store **and** the purchase could not even be saved (the storage failed). The console prints the whole command. | Run that command by hand (`ichiba store give ...` or `ichiba tebex grant ...`) once the store runs, and check [Kaku did NOT start](#kaku-did-not-start). |
| Nothing at all about the purchase | Tebex did not run the command. | Check the package commands in the Tebex panel and that the official Tebex plugin is connected to your store. |

If the store is running and the console shows no line about it, run `ichiba store status` or `ichiba tebex status` and check that the product id (`Store_Catalog`) or the rank id (`Rank_Catalog` in `plugins/Kaku/ranks.yml`) in the Tebex command exists, spelled the same. The commands `chatalyst store give ...` and `chatalyst tebex grant ...` still work and are saved the same way. See [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#a-purchase-that-arrives-when-no-store-is-running).

## Still stuck

Ask on Discord (https://discord.gg/uWTNeBmMT3). Include your server software and version, the Chatalyst version and the full startup log.