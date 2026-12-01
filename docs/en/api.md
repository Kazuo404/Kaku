# Developer API

For plugin developers - the Chatalyst service, the titles and achievements API, its events and the PlaceholderAPI values.

This page is for developers who want to connect their own plugin to the family. Server owners do not need it.

> [!NOTE]
> The API is split between two plugins. **Kaku**, the free core, holds the titles and achievements API: `TitlesApi` and the `Title*Event` classes, in the package `dev.kaku.core.api` of `Kaku-<version>.jar` (implemented by [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)). **Chatalyst**, the chat plugin, holds everything else on this page: `ChatalystApi`, `ChatalystParties` and the chat events, in the package `dev.kaku.chatalyst.api` of `Chatalyst-API-<version>.jar`. If you only use titles, you can compile against Kaku alone and get `TitlesApi` from Bukkit's `ServicesManager`, without depending on Chatalyst.

Chatalyst offers a versioned service, a separate compile-time API jar, events that fire after data is saved, and PlaceholderAPI values.

## Getting the API

Install the normal Chatalyst jar on the server. Keep the smaller `Chatalyst-API-<version>.jar` only in your project.

1. Copy the API jar into your project's `libs/` folder.
2. Declare it as `compileOnly` (Gradle) or `provided` (Maven), so it is never bundled.
3. Add Chatalyst to `depend` (required) or `softdepend` (optional) in your `plugin.yml`.
4. Get `ChatalystApi` in `onEnable()`.

```kotlin
dependencies {
    compileOnly(files("libs/Chatalyst-API-2.0.0.jar"))
    // Only if you use titles: TitlesApi and the Title*Event classes are in the Kaku jar.
    compileOnly(files("libs/Kaku-<version>.jar"))
}
```

```yaml
depend: [Chatalyst]
```

```java
ChatalystApi api = ChatalystApi.get()
    .orElseThrow(() -> new IllegalStateException("Chatalyst is unavailable"));
TitlesApi titles = api.titles();

TitleProfile profile = titles.profile(player.getUniqueId());
titles.equipped(player.getUniqueId()).ifPresent(title ->
    getLogger().info(title.displayName()));
```

> [!NOTE]
> `ChatalystApi.API_VERSION` is independent from the plugin version.

## Titles and achievements service

The public `TitlesApi` interfaces and `Title*Event` classes live in **Kaku**, in the package `dev.kaku.core.api` (it was `dev.chatalyst.api` before Kaku API 4: recompile against the new names), and are implemented by **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/en/kanban.html)**. When Kanban is installed, `ChatalystApi.titles()` delegates to it; without Kanban it returns an unavailable stub (empty catalog, failing mutations). Plugins that do not depend on Chatalyst can also fetch `TitlesApi` directly from Bukkit's `ServicesManager`.

| Area | Operations |
|---|---|
| Read snapshots | `catalog`, `catalogFor`, `find`, `equipped`, `isUnlocked`, `profile`, `collections`, `ranking` |
| Player changes | `equip`, `unequip`, `grant`, `revoke`, with typed results and actor, cause and reason context |
| Progress | `progress` and `evaluate` return futures and run on the player's entity scheduler (Folia included) |
| Catalog administration | `create`, `update`, `duplicate`, `delete`, collection presentation and catalog settings |

All returned objects are immutable snapshots. Secret locked titles have no definition in `catalogFor`, and hidden locked titles are left out.

### Handle typed results

Treat `SUCCESS` and `NO_CHANGE` as success, and log the rest with their message:

```java
TitleMutationResult result = titles.equip(
    player.getUniqueId(), "champion", TitleMutationContext.api());

if (!result.successful()) {
    getLogger().warning(result.status() + ": " + result.message());
}
```

### Evaluate progress safely

```java
titles.evaluate(player).thenAccept(result -> {
    if (result.successful() && !result.unlocked().isEmpty()) {
        getLogger().info("New titles: " + result.unlocked().size());
    }
});
```

## Events

Title events fire only after the change is saved. They carry a `TitleMutationContext` with the cause, the optional actor and the reason.

| Event | When |
|---|---|
| `TitleUnlockEvent` | A new permanent or seasonal unlock is stored. |
| `TitleEquipEvent` | A title becomes the player's selection. |
| `TitleUnequipEvent` | The selection is removed, also when the title is revoked. |
| `TitleRevokeEvent` | An unlock is removed. |
| `TitleCollectionCompleteEvent` | A new unlock completes a collection. |
| `TitleCatalogChangeEvent` | A title is created, updated, duplicated or deleted. |

`ChannelMessageEvent`, `ChannelSwitchEvent`, `RuleMatchEvent` and `RuleReplaceEvent` are also available in `dev.kaku.chatalyst.api` (before Chatalyst API 3 it was `dev.chatalyst.api`). If an event is asynchronous, schedule world or entity access on the right scheduler.

```java
@EventHandler
public void onTitleUnlock(TitleUnlockEvent event) {
    getLogger().info(event.getPlayerId() + " unlocked " + event.getTitle().id());
}
```

## Parties for your plugin

Add your own group to `Type: PARTY` channels. Register it in `onLoad()`, because Chatalyst reads its channels while it enables. If you register later, run `/cht reload`.

```java
@Override
public void onLoad() {
    if (getServer().getPluginManager().getPlugin("Chatalyst") != null) {
        ChatalystParties.register("myplugin-claim", player -> {
            String claim = claimIdOf(player);
            return claim == null ? List.of() : List.of(claim);
        });
    }
}
```

Return every group the player belongs to. Two players share the channel when their groups overlap, and an empty list means no group. It runs on the player's own thread about every two seconds, so keep it fast. Add `softdepend: [Chatalyst]` to your `plugin.yml`, then use it in `chat.yml`:

```yaml
Channels:
  List:
    claims:
      Type: PARTY
      Party: myplugin-claim
      Format: chat
```

## Checks

`ChatalystApi.get()` also answers these, from any thread:

| Method | Answers |
|---|---|
| `isMuted(UUID)` | The player cannot chat, by a [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) mute or another mute plugin (`External_Mutes` in `integrations.yml`). |
| `isChatLocked()` | Chat is locked with `/chatlock`. |
| `channelExists(String)` | That channel is loaded. |

## Chat events

All of these can be cancelled.

| Event | When |
|---|---|
| `PlayerMuteEvent` | Before [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/en/mamori.html) mutes a player. Chatalyst fires it, so it needs both plugins installed. `getUntil()` is `-1` for a permanent mute. |
| `PlayerMentionEvent` | Before a mentioned player is notified. Cancelling skips the sound. |
| `PrivateMessageEvent` | Before a private message is delivered. |

## PlaceholderAPI

Chatalyst's placeholders work in any plugin that supports PlaceholderAPI, and natively in TAB. The full list is in [Placeholders](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/placeholders.html).