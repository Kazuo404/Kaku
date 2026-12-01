# Updating

Update Chatalyst by swapping the jar. Your settings are kept and new options are added for you.

Updating Chatalyst is a jar swap. Your configuration, player data and the features you turned on are kept. New options that come with an update are added to your files automatically.

## Update in three steps

1. Stop the server.
2. Replace the old `Chatalyst-<version>.jar` in `plugins/` with the new one. Remove the old jar so only one Chatalyst jar is left.
3. Start the server and check the console for the Chatalyst banner.

> [!WARNING]
> A new jar always needs a full restart. `/cht reload` only re-reads the YAML files; it cannot load new code.

## What happens to your files

- Every file has an internal version (`Config_Version` in `config.yml`). On startup Chatalyst adds the options that are new in this version and keeps every value you changed. Do not edit or remove `Config_Version`.
- The on/off switches of the optional features are never changed. If you left mail off, it stays off after the update.
- Player data (nicknames, mail, mutes, warnings, titles) is kept as it is.

Default entries you deleted from a file stay deleted after an update and after a restart.

## Updating to 2.0.0

Update Kaku and every plugin of the family to 2.0.0 together.

Chatalyst 2.0.0 removes three features:

| Removed | What happens on your server |
|---|---|
| Server books (`/book`) | The command and its permissions (`chatalyst.command.book`, `chatalyst.book.admin`) are gone. `Actions.Open_Book` in a rule does nothing. |
| Live chat translation | Players read chat as it was written. `/toggle translate` is gone. |
| Chest locks (`/candado`, `/lock`) | **Chests that had a lock are no longer protected.** The permissions `chatalyst.command.lock` and `chatalyst.lock.bypass` are gone. |

> [!WARNING]
> If your players relied on chest locks, set up a protection plugin **before** you start the server with 2.0.0.

Your files stay on disk: `books.yml`, `chestlocks.yml` and the `Translation` section of `integrations.yml` are not deleted or changed, and Chatalyst no longer reads them. The first time it starts, the console says which of them it found. You can delete them whenever you want.

- **Check your own commands.** A [custom command](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/custom-commands.html), a [newcomer](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/newcomers.html) command or a rule action that runs `book ...` stops working. Remove it or replace it.
- **[Custom commands](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/custom-commands.html) stay.** Nothing changes in them.
- **Your language files are kept as they are**, so a menu description of an older install may still mention books or translation.

## Updating to 1.0.1

- **New colors on new installs only.** The shipped messages now use white, grey and the standard Minecraft colors. Your server keeps its files as they are. To take the new look for one file, rename it (for example `formats/chat.yml` to `chat.yml.old`) and restart: a fresh copy is created. Copy your own changes back from the old one.
- **Update every server of a network.** [Private messages across servers](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/private-messages.html#across-servers) are new, so all of them need this version.
- **Muted players** can no longer talk through `/sc`, `/channel send` or `/minecraft:me`.
- **New:** the [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) (off until you turn it on), `/giveall` for [giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html) to everyone (giveaways are now in Matsuri, see below), and tickets that can be passed to a higher rank, see [Reports](https://kazuo404.github.io/Chatalyst-source/mamori/en/reports.html).

## The family now works together

Update Kaku and the plugins of the family together, so every one of them joins the new front desk. Nothing in your files changes. What is different:

- **`/kaku` is the front desk.** It shows which plugins are running, their commands, a doctor and the reload of the whole family. See [Manage the family](family.md). After updating, run `/kaku` and check that every plugin says `running`.
- **`/cht help` and `/cht doctor` are the ones of the whole family**, not only of Chatalyst. Each person sees only the commands they can use.
- **`/cht reload` reloads Chatalyst only**, and says at the end that `/kaku reload all` reloads everything. It does not reload the web panel any more: Mado reloads as a plugin of its own, always last.
- **The "Reload configuration" button of the web panel reloads the whole family**, one line per plugin.
- **One storage command.** `/cht storage` and `/kaku storage` are the same command with one lock, and after an import every plugin of the family refreshes its data. See [Storage](storage.md#moving-from-yaml-to-a-database).
- **If Ichiba does not start, your Tebex purchases are saved** and delivered when it starts. See [Manage the family](family.md#your-tebex-purchases-are-not-lost).
- **A module that fails does not take the plugin down.** Only that module is switched off in Ichiba or Matsuri, and `/kaku status` says so. See [isolated modules](family.md#isolated-modules).

## Every jar of the family at the same version

From this version on, Kaku and every plugin of the family must be updated **together**: a plugin from an older download does not start with the new Kaku (and the other way round). The console says which jar is old. Your files, data and permissions do not change.

If you wrote your own plugin against the API, the package names changed: `dev.chatalyst.api` is now `dev.kaku.chatalyst.api` (Chatalyst API 3) and the title API is in `dev.kaku.core.api` (Kaku API 4). Recompile against the new jars. See [API](api.md).

## Updating from Chatalyst 1.0.0: the storage moves to Kaku

The `Database` section (YAML, SQLite or MySQL) used to be in `plugins/Chatalyst/config.yml`. Now the storage belongs to Kaku and its settings live in `plugins/Kaku/config.yml`. Update Kaku and Chatalyst together and restart. Then:

- **The first start imports your settings.** Kaku copies the whole `Database` section of `plugins/Chatalyst/config.yml` into `plugins/Kaku/config.yml` and leaves `plugins/Kaku/.imported-from-chatalyst`. The console says `Imported the Database section from plugins/Chatalyst/config.yml into plugins/Kaku/config.yml.` and the rest of the line explains that nothing was removed. It happens once.
- **Nothing is moved.** Your data stays in `plugins/Chatalyst/data`, and Kaku writes that folder in `Database.Data_Folder`. Only a brand new server uses `plugins/Kaku/data`. Nothing is removed from `plugins/Chatalyst/` either.
- **The old copy is ignored from then on.** Edit `plugins/Kaku/config.yml` and run `/kaku reload`. If the old section in Chatalyst's `config.yml` differs, Kaku warns you; you can delete that section whenever you like, it does nothing.
- **`/chatalyst reload` no longer reconnects the database.** Use `/kaku reload`. `/chatalyst storage` and `/kaku storage` are the same command: either `chatalyst.admin` or `kaku.admin` can use it.
- **If Kaku cannot open the storage, it does not start, and no plugin of the family starts.** That includes the first import when `plugins/Chatalyst/config.yml` cannot be read: Kaku will not guess where your data lives. Do not delete `plugins/Kaku/config.yml`: if you do and the Chatalyst copy says MySQL or SQLite, Kaku refuses to start until you restore it or delete `plugins/Kaku/.imported-from-chatalyst` to import again.

The details, with the exact console lines, are in [Storage & database](storage.md#updating-from-chatalyst-100). If Kaku does not start, see [Common problems](troubleshooting.md#kaku-did-not-start).

## Moving features to other plugins of the family

Some features that used to be part of Chatalyst now live in their own plugin of the family:

| Feature | Now in | Its folder |
|---|---|---|
| [Auction house and trade](https://kazuo404.github.io/Chatalyst-source/ichiba/en/market.html) (`/ah`, `/trade`), [balance top](https://kazuo404.github.io/Chatalyst-source/ichiba/en/economy.html), [gift boxes](https://kazuo404.github.io/Chatalyst-source/ichiba/en/gifts.html), [perk rentals](https://kazuo404.github.io/Chatalyst-source/ichiba/en/rentals.html) | [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html) | `plugins/Ichiba/` |
| The [item store and Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html) (paid ranks, `/ranks`, purchase celebrations) | [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html) | `plugins/Ichiba/` (`store.yml`, `tebex.yml`) |
| The [rank catalog](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#the-rank-catalog) (`Rank_Catalog`) | Kaku | `plugins/Kaku/ranks.yml` |
| [Chat quiz](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html#chat-quiz), [giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html) (`/giveaway`, `/giveall`, `/streamgiveaway`), [scheduled events](https://kazuo404.github.io/Chatalyst-source/matsuri/en/events.html) | [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html) | `plugins/Matsuri/` |
| [Tab list, nametags](https://kazuo404.github.io/Chatalyst-source/kanban/en/nametags.html), [tags, titles & animated rank effects](https://kazuo404.github.io/Chatalyst-source/kanban/en/tags.html) (`/tag`, `/tagcontador`), [floating signs and colored signs](https://kazuo404.github.io/Chatalyst-source/kanban/en/signs.html) (`/cartel`) | [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html) | `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `holograms.yml`, `signs.yml`, `data/`, `images/`) |
| The [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) (`Panel` in `config.yml`, the activity log and the textures) | [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html) | `plugins/Mado/` |
| The [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html) (the `Discord` section, with the bot token) | Hashi | `plugins/Hashi/config.yml` |
| Staff moderation: [mutes, bans and warning points](https://kazuo404.github.io/Chatalyst-source/mamori/en/punishments.html), the [staff suite](https://kazuo404.github.io/Chatalyst-source/mamori/en/staff-suite.html) (`/staff`, freeze, vanish...), [reports and tickets](https://kazuo404.github.io/Chatalyst-source/mamori/en/reports.html), the detection (x-ray, autoclick, item watch, anti-exploit, staff item audit), the container and combat logs and staff security | [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) | `plugins/Mamori/` (`staff.yml`, `detection.yml`, `reports.yml`) |

To keep using them, add `Ichiba-<version>.jar`, `Matsuri-<version>.jar`, `Kanban-<version>.jar`, `Mado-<version>.jar`, `Hashi-<version>.jar` and/or `Mamori-<version>.jar` to `plugins/` next to Kaku and Chatalyst. Chatalyst no longer runs these features and `/chatalyst reload` no longer reloads them. Use `/ichiba reload`, `/matsuri reload`, `/kanban reload`, `/mado reload`, `/hashi reload` and `/mamori reload` instead.

**Your settings come with you.** The first time Ichiba, Matsuri or Mado starts next to `plugins/Chatalyst/`, it copies what you had there into its own folder: the whole files (`gifts.yml`, `rentals.yml`, `chatgames.yml`, `events.yml`, `giveaway.yml`) as they are, with your comments, the `Balance_Top`, `Market` and `Trade` sections of `economy.yml`, your language setting and your texts from `lang/`. Nothing is removed from `plugins/Chatalyst/`. From then on each plugin only reads its own folder. Your LuckPerms setup keeps working: each plugin has new permission names that start with its own name (`ichiba.*`, `matsuri.*`, `kanban.*`, `mado.*`, `hashi.*`, `mamori.*`), and the old `chatalyst.*` names still work as aliases.

### Giveaways now belong to Matsuri

The giveaways (`/giveaway`), the prize for everyone (`/giveall`) and the streamer giveaway (`/streamgiveaway`) are now part of Matsuri. Matsuri needs Kaku and does not need Chatalyst. If you used them, add `Matsuri-<version>.jar` next to Kaku. Then:

- **Settings:** they are in `plugins/Matsuri/giveaway.yml`, no longer in `plugins/Chatalyst/giveaway.yml`. Reload with `/matsuri reload`, not `/cht reload`.
- **The first start brings your work over, once.** Matsuri copies your `plugins/Chatalyst/giveaway.yml` and the giveaway texts you changed in `plugins/Chatalyst/lang/`, and leaves `plugins/Matsuri/.imported-giveaways-from-chatalyst`. This also happens on a server where Matsuri was already running. Nothing is removed from `plugins/Chatalyst/`.
- **Permissions:** the new names start with `matsuri.` (`matsuri.command.giveaway...`, `matsuri.giveaway...`, `matsuri.command.giveall...`, `matsuri.giveall...`). The old `chatalyst.command.giveaway...`, `chatalyst.giveaway...`, `chatalyst.command.giveall...` and `chatalyst.giveall...` names still work as aliases, so your LuckPerms setup keeps working.
- **Rank and store prizes** still come out of the store, which is now Ichiba's, when Ichiba is installed. Without Ichiba, a rank prize is given directly in LuckPerms with the name of the group.
- **What was saved stays where it was.** Prizes in play, the history and the streamer deposits live in the common storage of Kaku. Nothing is moved.

The details are in [Giveaways](https://kazuo404.github.io/Chatalyst-source/matsuri/en/giveaways.html) and [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/en/matsuri.html#coming-from-an-older-chatalyst).

### The auction house and trade now belong to Ichiba

`/ah` (auction house, also `/auctionhouse`, `/subastas`, `/subasta`) and `/trade` (direct trade, also `/intercambio`, `/intercambiar`) are now part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html). Ichiba needs Kaku and does not need Chatalyst. If you used them, add `Ichiba-<version>.jar` next to Kaku. Then:

- **Settings:** the `Market` and `Trade` sections are in `plugins/Ichiba/market.yml` (both off by default). After editing, run `/ichiba reload`. `/chatalyst reload` no longer reloads the market.
- **What stays in Chatalyst:** `Trade_Plugins`, the announcement in chat of the markets of *other* plugins (AuctionHouse, QuickShop...), stays in `plugins/Chatalyst/economy.yml`.
- **The first start brings your work over, once.** Ichiba copies `Market` and `Trade` from `plugins/Chatalyst/economy.yml` (or from an old `config.yml` or `moved-out.yml`) and the market texts you changed in `plugins/Chatalyst/lang/`, and leaves `plugins/Ichiba/.imported-market-from-chatalyst`. The console says:

```text
Imported your auction house and trade settings from plugins/Chatalyst into plugins/Ichiba: Market (economy.yml), Trade (economy.yml), market texts in 1 language file(s). Nothing was removed from plugins/Chatalyst.
```

- **Permissions:** the new names are `ichiba.command.market`, `ichiba.command.trade`, `ichiba.market.admin`, `ichiba.market.bypasslimit`, `ichiba.market.manage`, `ichiba.market.reconcile`, `ichiba.market.highlight.vip`, `ichiba.market.highlight.mvp` and `ichiba.market.limit.<n>`. The old `chatalyst.*` names (`chatalyst.command.market`, `chatalyst.market.admin`, `chatalyst.market.limit.<n>`...) still work as aliases, so your LuckPerms setup keeps working.
- **What was saved stays where it was.** Open listings, the stash (`/ah claim`) and the history live in the common storage of Kaku. Nothing is moved.
- **Without Chatalyst** `/ah` and `/trade` work: the announcements go to all players and there are no Discord cards. With Chatalyst, they go to its `trade` and `auction` channels, and with Hashi the sales reach Discord.

The details are in [Market & trading](https://kazuo404.github.io/Chatalyst-source/ichiba/en/market.html) and [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html#coming-from-an-older-chatalyst).

### The rank catalog now belongs to Kaku

`Rank_Catalog`, the list of your ranks with their LuckPerms group, Discord role and Tebex data, now lives in **`plugins/Kaku/ranks.yml`**, with the same keys for each rank (`LuckPerms_Group`, `Discord_Role_Id`, `Discord_Priority`, `Discord_Control`, `Tebex_Enabled`, `Tebex_Duration`, `Presentation`, `Shop`). Kaku reads it, so the Discord rank sync, the store and Tebex in Ichiba, and the rank prizes of the giveaways in Matsuri (which now give the right group even without Chatalyst) all use the same catalog.

- **Reload** with `/kaku reload`. It says `Ranks: ranks.yml was reloaded (N rank(s)).`
- **The first start brings it over, once.** Kaku copies the catalog from `plugins/Chatalyst/integrations.yml` (or from an old `config.yml` or `moved-out.yml`) and leaves `plugins/Kaku/.imported-ranks-from-chatalyst`. The console says:

```text
Imported the rank catalog (2 rank(s)) from plugins/Chatalyst/integrations.yml into plugins/Kaku/ranks.yml. Nothing was removed from plugins/Chatalyst; from now on the ranks live in Kaku's file (/kaku reload).
```

- **A syntax error does not lose your ranks.** If `ranks.yml` has a YAML syntax error, Kaku keeps the previous catalog and `/kaku reload` says `... has a YAML syntax error: ... The previous catalog stays in use.`
- **If the Chatalyst file cannot be read**, Kaku starts with no catalog, says so as SEVERE in the console, and tries again on every start and on `/kaku reload`. While the catalog is empty Tebex rejects the deliveries, which is why it warns you. Fix the file and run `/kaku reload`.
- **The purchase celebration editor** (`/ichiba tebex gui`) saves what belongs to each rank in `plugins/Kaku/ranks.yml`. The global design is saved in `Tebex.Presentation` of `plugins/Ichiba/tebex.yml`.

The details are in [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#the-rank-catalog) and [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html#rank-sync).

### The store and Tebex now belong to Ichiba

The one-time item store (`Store`, `Store_Catalog`, `Store_Sections`), Tebex (paid ranks, the `/ranks` storefront and the purchase celebrations) and their commands `/store` and `/ranks` are now part of [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html). Ichiba needs Kaku and does not need Chatalyst. If you sell with them, add `Ichiba-<version>.jar` next to Kaku. Then:

- **Settings:** the item store is in `plugins/Ichiba/store.yml` and Tebex in `plugins/Ichiba/tebex.yml`, both off by default. After editing, run `/ichiba reload`. `/chatalyst reload` no longer reloads them. The rank catalog stays in `plugins/Kaku/ranks.yml`.
- **The first start brings your work over, once.** Ichiba copies `store.yml` from `plugins/Chatalyst/` as it is, with your comments; the `Tebex` section of `integrations.yml` (or of an old `config.yml` or `moved-out.yml`) into `tebex.yml`; and the store texts you changed in `plugins/Chatalyst/lang/`. It leaves `plugins/Ichiba/.imported-store-from-chatalyst` (and `.chatalyst-store-import-pending` while a part is still to be retried). The console says:

```text
Imported your store and Tebex settings from plugins/Chatalyst into plugins/Ichiba: store.yml, Tebex (integrations.yml), ... Nothing was removed from plugins/Chatalyst.
```

- **If a file cannot be read** (a YAML error in `store.yml`, for example), the console says the catalog you had is **not** active, Ichiba does not replace it with the factory one and tries again on the next start. Fix the file in `plugins/Chatalyst/` and restart.
- **Your Tebex commands keep working.** `chatalyst store give ...` and `chatalyst tebex grant ...` are still valid in your Tebex panel: with Chatalyst, its bridge answers them; without it, Ichiba does (`Chatalyst is not installed: /chatalyst store|tebex ... is answered by Ichiba, so the commands in your Tebex panel keep working.`). New packages should use `ichiba store give ...` and `ichiba tebex grant ...`.
- **A purchase that arrives while the store is not running is saved, never lost.** See [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#a-purchase-that-arrives-when-no-store-is-running).
- **Permissions:** the new names are `ichiba.command.ranks`, `ichiba.command.store`, `ichiba.admin.store`, `ichiba.admin.tebex`, `ichiba.admin.tebex.presentation` and `ichiba.sign.shop`. The old `chatalyst.*` names (`chatalyst.command.ranks`, `chatalyst.command.store`, `chatalyst.admin.store`, `chatalyst.admin.tebex`, `chatalyst.admin.tebex.presentation`, `chatalyst.sign.shop`) still work as aliases, so your LuckPerms setup keeps working.
- **What was saved stays where it was.** The Tebex entitlements, the pending deliveries and the history live in the common storage of Kaku. Nothing is moved. A shop sign placed before still works.
- **The Discord side is Hashi's:** the Discord account link, the rank sync with Discord, the reward for linking (`Discord.Linking.Reward.Product`) and for boosting (`Discord.Boost.Product`), and the mandatory-link gate for buyers are set in `plugins/Hashi/config.yml`. The two rewards name a product of Ichiba's store by its id: without Ichiba there is no store and the reward waits.

The details are in [Store, ranks & Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/en/store.html#coming-from-an-older-chatalyst) and [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/en/ichiba.html#the-store-and-tebex).

### The web panel now belongs to Mado

The web panel is now the **[Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html)** plugin. Mado needs Kaku and does not need Chatalyst, but the sanctions and reports it shows come from [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) and the chat from Chatalyst, so keep them. If you used the panel and update Chatalyst without adding Mado, the panel is gone: `/chatalyst panel` answers that there is no web panel on the server until you put `Mado-<version>.jar` in `plugins/`.

- **Settings:** they are in `plugins/Mado/config.yml`, no longer in the `Panel` section of `plugins/Chatalyst/config.yml`. Reload with `/mado reload`, not `/cht reload`.
- **The first start brings your work over, once.** Mado copies the `Panel` section (with the service token and the Discord secret), your language setting, the activity log (`panel-audit.log`), the textures you had downloaded (`panel-textures/`) and the panel texts you changed in `plugins/Chatalyst/lang/`. Nothing is removed from `plugins/Chatalyst/`. The console says:

```text
Imported what you had set up for the web panel in plugins/Chatalyst into plugins/Mado: Panel (config.yml), language (config.yml), panel-audit.log, panel-textures, texts in 1 language file(s). Nothing was removed from plugins/Chatalyst; from now on Mado only reads its own folder.
```

- **If part of it fails** (a YAML error in `config.yml`, for example), Mado starts with its factory file, the console says which one, and the next start tries again. The marks are `.imported-from-chatalyst` and `.chatalyst-import-pending` in `plugins/Mado/` (see [the import marks](#the-import-marks)).
- **Staff sign in the same way.** `/chatalyst panel` still gives the code, and so does `/mado panel`. The permissions are now `mado.panel`, `mado.panel.features`, `mado.panel.live`, `mado.panel.alerts`, `mado.panel.audit`, `mado.panel.offline` and `mado.panel.console`; the old `chatalyst.panel...` names still work as aliases. Mado adds `mado.admin` for `/mado reload`.
- **What stays in Chatalyst:** the commands that give the code. `Staff_Activity` (the service hours the panel shows) is now Mamori's, in `plugins/Mamori/staff.yml`.

The details are in [Web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html) and [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html#coming-from-an-older-chatalyst).

### The Discord bot now belongs to Hashi

The Discord bot is now the **Hashi** plugin (see [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html)). Hashi needs Kaku and does not need Chatalyst: with Chatalyst installed the bot also shows your chat channels, sanctions and reports. If you used the bot and update Chatalyst without adding Hashi, the bot is gone: put `Hashi-<version>.jar` in `plugins/`.

- **Settings:** they are in the `Discord` section of `plugins/Hashi/config.yml`, no longer in `integrations.yml` of Chatalyst. Reload with `/hashi reload`, not `/cht reload`.
- **The first start brings your work over, once.** Hashi copies the `Discord` section (the bot token included) from `plugins/Chatalyst/integrations.yml` (or from an old `config.yml` or `moved-out.yml`), the Discord texts you changed in `plugins/Chatalyst/lang/` and, if you had one, the license-issuer file. Nothing is removed from `plugins/Chatalyst/`. If something cannot be read, Hashi tries again on the next start (marks in [the import marks](#the-import-marks)).
- **Permissions:** the new names are `hashi.command.discord`, `hashi.discord.exempt` and `hashi.discord.mention`; the old `chatalyst.command.discord`, `chatalyst.discord.exempt` and `chatalyst.discord.mention` still work as aliases. Hashi adds `hashi.admin` for `/hashi status`, `/hashi doctor` and `/hashi reload`.
- **Test the connection** with `/hashi doctor`. `/chatalyst doctor discord` is a shortcut for it.

### Tags, titles & effects now belong to Kanban

The unlockable title catalog (`/tag`), personal prefix/suffix tags, title counters (`/tagcontador`) and animated rank tags (`tagfx.yml`) are now part of **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)**, alongside the tab list and nametags. Kanban needs only Kaku and does not need Chatalyst. If you used tags, titles or animated rank effects, add `Kanban-<version>.jar` next to Kaku. Then:

- **Settings:** they live in `plugins/Kanban/tags.yml`, `plugins/Kanban/tagfx.yml` and `Tag.Max_Length` in `plugins/Kanban/config.yml`, no longer in `plugins/Chatalyst/`. Reload with `/kanban reload`, not `/cht reload`.
- **The first start brings your work over, once.** Kanban copies `tags.yml`, `tagfx.yml`, the `Tag` section from `players.yml` and the `tag.*` texts you changed in `plugins/Chatalyst/lang/`, using its own import mark (so servers where Kanban was already running still get this import once). Nothing is removed from `plugins/Chatalyst/`.
- **Permissions and placeholders keep working.** The new permissions are `kanban.tag`, `kanban.tag.color`, `kanban.tag.others`, `kanban.tag.admin`, `kanban.admin.tags` and `kanban.tag.realname`, and the old `chatalyst.tag*` and `chatalyst.admin.tags` nodes still work as aliases. Kanban registers `%kanban_title_*%`, `%kanban_counter_*%`, `%kanban_achievement_*%`, `%kanban_collections_*%` and `%kanban_fx_*%`, and when Chatalyst is installed, `{tag_prefix}`, `{tag_suffix}` and the legacy `%chatalyst_*%` title/effect placeholders keep working too.
- **What was saved stays where it was.** Unlocked titles, equipped titles, personal tags, counters, points and pending rewards live in Kaku's shared storage. Nothing is moved.

The details are in [Tags, titles & effects](https://kazuo404.github.io/Chatalyst-source/kanban/en/tags.html#coming-from-chatalyst) and [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html#coming-from-chatalyst).

### Floating signs and colored signs now belong to Kanban

The floating signs (`/cartel`, with their pixel art, map murals and animations) and the colored text on real signs (`Fancy_Signs`) are now part of **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)**, with the other things players read. Kanban needs only Kaku and does not need Chatalyst. If you used them, add `Kanban-<version>.jar` next to Kaku. Then:

- **Settings:** `holograms.yml` and `signs.yml` live in `plugins/Kanban/`. `Fancy_Signs` is no longer in `players.yml`. Reload with `/kanban reload`, not `/cht reload`.
- **The first start brings your work over, once.** Kanban copies your signs and murals (`data/holograms.yml`, `data/murals.yml`), the `images/` folder, the settings that differ from the factory ones and the texts you changed, using its own import mark. Nothing is removed from `plugins/Chatalyst/`, and the signs already placed in your worlds are recognized, not duplicated.
- **Permissions keep working.** The new ones are `kanban.command.hologram`, `kanban.hologram.*` and `kanban.sign.*`; the old `chatalyst.command.hologram`, `chatalyst.hologram.*` and `chatalyst.sign.*` nodes still work as aliases. The click commands of the signs are now `/kanban:cartel`.
- **Moderation reasons:** the named styles (`<galaxy>Reason`) in kick, ban and mute reasons now come from Kanban. Without it those reasons still take colors and gradients.

The details are in [Signs and holograms](https://kazuo404.github.io/Chatalyst-source/kanban/en/signs.html#coming-from-chatalyst).

### Staff moderation now belongs to Mamori

Chatalyst is now only the chat. Everything the staff uses to moderate players is the **[Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html)** plugin: `/mute` and warning points, the staff suite (`/staff`, `/ban`, `/kick`, `/freeze`, `/vanish`, inventory checks, alts, history, lockdown), reports and tickets, the detection, the container and combat logs and staff security. Mamori needs only Kaku and does not need Chatalyst. **If you update Chatalyst without adding Mamori, there is no `/ban`, `/mute` or `/staff` on the server any more**: put `Mamori-<version>.jar` in `plugins/` next to Kaku. Then:

- **Settings:** they are in `plugins/Mamori/`: `staff.yml` (`Mute`, `Warning_Points`, `Staff_Moderation`, `Staff_Activity`, `Staff_Security` and the live alerts of the container and combat logs), `detection.yml` and `reports.yml`. `moderation.yml` of Chatalyst keeps only the chat moderation (anti-spam, anti-bot, chat security, command blocker, chat log, command cooldowns). Reload with `/mamori reload`, not `/cht reload`.
- **The first start brings your work over, once,** in three parts (detection, reports, staff), each with its own import mark: the sections above, the texts you changed in `plugins/Chatalyst/lang/`, the old item audit logs and the service hours (`staff-activity.json`). Nothing is removed from `plugins/Chatalyst/`.
- **Your data does not move.** Bans, mutes, warnings, history, notes, alts and reports are the same records in the storage of Kaku; Mamori reads them from there.
- **Permissions keep working.** The new names are `mamori.*` (`mamori.command.ban`, `mamori.report.manage`, `mamori.staff.*`...); the old `chatalyst.*` names still work as aliases. A plugin that asks for an old name by itself (a permission check in another plugin's config, for example) should ask for the `mamori.*` node: the old names are never given by default, so an operator without them does not count.
- **Commands keep their names.** The prefixed form is now `/mamori:ban` instead of `/chatalyst:ban`. A command written as `chatalyst:tempban` in your imported settings is renamed for you.
- **What stays in Chatalyst:** the chat filter and its warning points (they reach Mamori when it is installed), `/clearchat`, `/chatlock`, `/slowmode`, `/chatlog`, private messages and `/spy`, the staff channel (`/staffchat`) and the detection of the question that opens a support request ("any admin?"). `/support` itself and the staff and player directories of a network are Mamori's.
- **Update both together.** An old Chatalyst that still has the staff moderation inside and the new Mamori would fight over the same bans, so Mamori does not start those parts while it sees one (`/mamori status` says so).

The details are in [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html#coming-from-an-older-chatalyst).

### What `/cht doctor` tells you after updating

Nothing is deleted by itself, so after updating the old copies stay in `plugins/Chatalyst/` and Chatalyst ignores them. Editing them there changes nothing. `/cht doctor` lists them in one note, by file and by the plugin that owns each part now (the store and Tebex count too: `store.yml` and `Tebex` in `integrations.yml`, both Ichiba's):

```text
Left over from before the family split and ignored by Chatalyst (each plugin copied its part the first time it started): economy.yml: Market (Ichiba), Trade (Ichiba), Balance_Top (Ichiba) · integrations.yml: Rank_Catalog (Kaku) · whole files it no longer reads: gifts.yml, rentals.yml (Ichiba), chatgames.yml, events.yml, giveaway.yml (Matsuri). Change them in plugins/Ichiba/, plugins/Kaku/, plugins/Matsuri/ instead; these copies can go once you no longer need to go back to an older Chatalyst
```

It covers two kinds of leftovers: **a section that moved, inside a file that stays** (such as `Market` in `economy.yml` or `Rank_Catalog` in `integrations.yml`), and **a whole file that is no longer read** (such as `gifts.yml`). An empty section from the factory file, like the `Rank_Catalog: {}` that Chatalyst 1.0.0 shipped, is not listed: there is nothing of yours to move. Make the changes in the new files.

You can delete those sections and files once the other plugin has imported them. See [Common problems](troubleshooting.md#i-changed-market-or-rankcatalog-in-pluginschatalyst-and-nothing-happens).

### The import marks

Ichiba, Matsuri, Kanban, Mado, Hashi and Mamori each leave small files in their folder to remember how an import went, and Kaku does the same for the rank catalog. You never have to create, edit or delete them.

| File | What it means |
|---|---|
| `.imported-from-chatalyst` | The import finished with no errors. It will not run again. |
| `.chatalyst-import-pending` | The import started but some part failed. The plugin tries the missing parts again on the next start. |
| `plugins/Matsuri/.imported-giveaways-from-chatalyst` | Matsuri imported the giveaways. Its pending twin is `.chatalyst-giveaways-import-pending`. |
| `plugins/Kanban/.imported-tags-from-chatalyst` | Kanban imported tags, titles and effects. Its pending twin is `.chatalyst-tags-import-pending`. |
| `plugins/Kanban/.imported-holograms-from-chatalyst` | Kanban imported the signs. Its pending twin is `.chatalyst-holograms-import-pending`. |
| `plugins/Ichiba/.imported-market-from-chatalyst` | Ichiba imported the auction house and trade. Its pending twin is `.chatalyst-market-import-pending`. |
| `plugins/Ichiba/.imported-store-from-chatalyst` | Ichiba imported the store and Tebex. Its pending twin is `.chatalyst-store-import-pending`. |
| `plugins/Mamori/.imported-detection-from-chatalyst` | Mamori imported the detection, the container and combat logs and staff security. Its pending twin is `.chatalyst-detection-import-pending`. |
| `plugins/Mamori/.imported-reports-from-chatalyst` | Mamori imported the reports and the Dynmap markers. Its pending twin is `.chatalyst-reports-import-pending`. |
| `plugins/Mamori/.imported-staff-from-chatalyst` | Mamori imported the mutes, warning points, the staff suite and the service hours. Its pending twin is `.chatalyst-staff-import-pending`. |
| `plugins/Kaku/.imported-ranks-from-chatalyst` | Kaku imported the rank catalog. Its pending twin is `.ranks-import-pending`: Kaku tries again on the next start or on `/kaku reload`. |

When a part fails, the console says which file could not be read, and the plugin starts with its factory copy of that file for now. Fix the file in `plugins/Chatalyst/` (usually a YAML mistake) and restart: the next start brings it over. A factory copy you have edited in the meantime is kept and not replaced.

### moved-out.yml

On a server updated from a very old version, where every setting was in one big `config.yml`, Chatalyst splits that file into its topic files on the first start. The sections that now belong to another plugin of the family (`Balance_Top`, `Gifts`, `Gift_Tiers`, `Rentals`, `Rental_Categories`, `Rental_Offers`, `Market`, `Trade`, `Store`, `Store_Catalog`, `Store_Sections`, `Tebex`, `Chat_Games`, `Chat_Game_Questions`, `Giveaway`, `Giveaway_Categories`, `Giveaway_Menu`, `Giveaway_Prizes`, `Panel`, `Nametag`, `Tab_List`, `TAB`, `Tag`, `Holograms`, `Hologram_Presets`, `Fancy_Signs`, `Discord`, `Rank_Catalog`, `Mute`, `Warning_Points`, `Staff_Moderation`, `Staff_Security`, `Staff_Item_Audit`, `Item_Watch`, `Autoclick`, `Xray`, `Anti_Exploit`, `Reports`, `Dynmap` and `Staff_Activity`) do not go into Chatalyst's files. They are saved in `plugins/Chatalyst/moved-out.yml`, so the plugin that owns them can import them, whichever starts first. The `Database` and `Staff_Activity` sections are the exception: they stay in `config.yml`, where Kaku and Mamori look for them.

Chatalyst never reads `moved-out.yml`. Once the plugins that own those sections have imported them (their folders have their import marks), you can delete it. The file only appears in that very old case; most servers never see it.

If a server was split before `moved-out.yml` existed, those sections may still be in Chatalyst's `config.yml`. `/cht doctor` points them out: Chatalyst ignores them, the plugin that owns each one imports it from there, and you can delete them from `config.yml` once imported.

## Get told about new versions

Chatalyst can check for a newer version on startup and tell admins when they join. It never downloads anything by itself. The settings are in `config.yml`:

```yaml
Updates:
  Check: true
  Url: ""
  Notify_Admins: true
  # Optional: link admins can click in the update notice (your marketplace resource page).
  Download_Url: ""
```

`Check` turns the check on or off: set it to `false` to turn it off. With `Url` empty, BuiltByBit copies ask BuiltByBit for the latest version. Set `Url` only to use your own address instead.

## If something looks wrong after an update

1. Run `/cht doctor`. It lists unknown or invalid settings with the exact line.
2. If a YAML file is broken, Chatalyst keeps running: it saves a copy of the broken `config.yml` as `config-broken-<date>.yml`, keeps your license key and starts with a clean file. Copy your changes back from the saved copy.
3. Still stuck? See [Common problems](troubleshooting.md) or ask on Discord.