# FAQ

Short answers to the questions server owners ask before and after installing Chatalyst.

Quick answers to common questions. For problems with a clear symptom, see [Common problems](troubleshooting.md).

## Does it work on Spigot?

No. Chatalyst uses Paper features, so it needs Paper, Purpur or Folia. See [Compatibility & conflicts](compatibility.md).

## Which Minecraft and Java versions?

Minecraft 1.21.1 to 26.3. Use Java 21 for 1.21.1 to 1.21.11, and Java 25 for 26.1 and newer.

## Do I need the other plugins of the family?

Only Kaku, the free core that every plugin of the family runs on. Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi and Kazari are separate jars: add only the ones you want, in any combination. See [Install in 5 minutes](install.md) and [Manage the family](family.md).

## Do I need PlaceholderAPI or LuckPerms?

No, both are optional. With LuckPerms, ranks and their colors appear in chat automatically. PlaceholderAPI adds `%placeholders%` from other plugins. The default format uses `%luckperms_prefix%`; without PlaceholderAPI, swap it for `{player_prefix}`.

## Can I keep my current chat plugin?

Use only one plugin that formats chat, or they will fight over each message. Moderation and other plugins are fine. See [Compatibility & conflicts](compatibility.md).

## Does it replace EssentialsX?

No. It works next to EssentialsX. Chatalyst loads first and takes the chat commands it provides (`/msg`, `/nick`, `/me`...); EssentialsX keeps everything else. Mail lives at `/inbox` so it never clashes with Essentials' `/mail`.

## Why are so many features off?

On purpose. A new install only turns on the chat and its protections, so your server runs only what you use. `/cht features` lists the extras and how to turn each one on. See [Turn on extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/features.html).

## Can I use my own colors?

Yes. The shipped messages use the normal Minecraft colors so they fit any server. Change them in the files, with color names, hex colors or gradients. Start with [Your first chat](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/first-chat.html).

## Can I moderate from a browser?

Yes, with the [web panel](https://kazuo404.github.io/Chatalyst-source/mado/en/web-panel.html), which is the [Mado](https://kazuo404.github.io/Chatalyst-source/mado/en/mado.html) plugin. It ships off.

## Is it in my language?

Every message is translated to each player's Minecraft language when a language file exists. English and Spanish are included; you can add more. See [Languages & messages](localization.md).

## Do Bedrock players (Geyser) see it correctly?

Yes. Menus have no filler items, which keeps them clean on touch screens, and animated rank tags (part of [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)) fall back to the plain tag for Bedrock players.

## Does it work on a network?

Yes. Chat channels, [private messages](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/private-messages.html#across-servers), staff tools, mail and moderation can be shared across servers through Velocity or BungeeCord, Redis and MySQL. See [Proxy & Redis networks](network.md).

## Will it slow my server down?

Chatalyst does its work off the main thread wherever it can and only runs the features you turn on. `/cht perf` shows a live snapshot. See [Performance](performance.md).

## Does it send data anywhere?

Bought on BuiltByBit: nothing to the author; the license and update checks go to BuiltByBit, and some optional features contact their own services (see [Privacy](privacy.md)). With a key issued by the author: a license notice with the key id, server address, versions and similar server details, never players, chat or files. See [License & activation](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/license.html) and [Privacy](privacy.md).

## Is Kagi the same as the Discord bot in Chatalyst?

No. The bot of the family, Hashi, is one you create for your own community. See [Discord bot](https://kazuo404.github.io/Chatalyst-source/hashi/en/discord-bot.html). Kagi is the support bot of the [Kazuo Community Discord](https://discord.gg/uWTNeBmMT3): it handles tickets and author-issued licenses, is not part of the plugin and never connects to your server.

## Where do I get help?

On the Discord community: https://discord.gg/uWTNeBmMT3.