# API para desarrolladores

Para desarrolladores de plugins - el servicio de Chatalyst, la API de títulos y logros, sus eventos y los valores de PlaceholderAPI.

Esta página es para desarrolladores que quieren conectar su propio plugin con la familia. Los dueños de servidores no la necesitan.

> [!NOTE]
> La API se reparte entre dos plugins. **Kaku**, el core gratuito, tiene la API de títulos y logros: `TitlesApi` y las clases `Title*Event`, en el paquete `dev.kaku.core.api` de `Kaku-<versión>.jar` (la implementa [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)). **Chatalyst**, el plugin de chat, tiene todo lo demás de esta página: `ChatalystApi`, `ChatalystParties` y los eventos del chat, en el paquete `dev.kaku.chatalyst.api` de `Chatalyst-API-<versión>.jar`. Si solo usas títulos, puedes compilar solo contra Kaku y obtener `TitlesApi` del `ServicesManager` de Bukkit, sin depender de Chatalyst.

Chatalyst ofrece un servicio versionado, un jar de API aparte para compilar, eventos que saltan después de guardar los datos y valores de PlaceholderAPI.

## Conseguir la API

Instala el jar normal de Chatalyst en el servidor. Guarda el `Chatalyst-API-<versión>.jar`, más pequeño, solo en tu proyecto.

1. Copia el jar de la API a la carpeta `libs/` de tu proyecto.
2. Decláralo como `compileOnly` (Gradle) o `provided` (Maven), para que nunca se empaquete.
3. Añade Chatalyst a `depend` (obligatorio) o `softdepend` (opcional) en tu `plugin.yml`.
4. Obtén `ChatalystApi` en `onEnable()`.

```kotlin
dependencies {
    compileOnly(files("libs/Chatalyst-API-2.0.0.jar"))
    // Solo si usas títulos: TitlesApi y las clases Title*Event están en el jar de Kaku.
    compileOnly(files("libs/Kaku-<versión>.jar"))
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
> `ChatalystApi.API_VERSION` no depende de la versión del plugin.

## Servicio de títulos y logros

Las interfaces públicas de `TitlesApi` y los eventos `Title*Event` viven en **Kaku**, en el paquete `dev.kaku.core.api` (antes de la API 4 de Kaku era `dev.chatalyst.api`: vuelve a compilar con los nombres nuevos), y los implementa **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)**. Cuando Kanban está instalado, `ChatalystApi.titles()` delega en él; sin Kanban devuelve una implementación no disponible (catálogo vacío y mutaciones con estado de fallo). Los plugins que no dependen de Chatalyst también pueden pedir `TitlesApi` directamente al `ServicesManager` de Bukkit.

| Área | Operaciones |
|---|---|
| Lectura | `catalog`, `catalogFor`, `find`, `equipped`, `isUnlocked`, `profile`, `collections`, `ranking` |
| Cambios del jugador | `equip`, `unequip`, `grant`, `revoke`, con resultados tipados y contexto de autor, causa y motivo |
| Progreso | `progress` y `evaluate` devuelven futuros y se ejecutan en el planificador de la entidad del jugador (Folia incluido) |
| Administración del catálogo | `create`, `update`, `duplicate`, `delete`, presentación de colecciones y ajustes del catálogo |

Todos los objetos devueltos son instantáneas inmutables. Los títulos secretos bloqueados no traen definición en `catalogFor`, y los ocultos bloqueados no aparecen.

### Tratar los resultados tipados

Trata `SUCCESS` y `NO_CHANGE` como éxito, y registra el resto con su mensaje:

```java
TitleMutationResult result = titles.equip(
    player.getUniqueId(), "champion", TitleMutationContext.api());

if (!result.successful()) {
    getLogger().warning(result.status() + ": " + result.message());
}
```

### Evaluar el progreso sin riesgos

```java
titles.evaluate(player).thenAccept(result -> {
    if (result.successful() && !result.unlocked().isEmpty()) {
        getLogger().info("New titles: " + result.unlocked().size());
    }
});
```

## Eventos

Los eventos de títulos saltan solo después de guardar el cambio. Llevan un `TitleMutationContext` con la causa, el autor si lo hay y el motivo.

| Evento | Cuándo |
|---|---|
| `TitleUnlockEvent` | Se guarda un desbloqueo nuevo, permanente o de temporada. |
| `TitleEquipEvent` | Un título pasa a ser el elegido por el jugador. |
| `TitleUnequipEvent` | Se quita el título elegido, también al revocarlo. |
| `TitleRevokeEvent` | Se quita un desbloqueo. |
| `TitleCollectionCompleteEvent` | Un desbloqueo nuevo completa una colección. |
| `TitleCatalogChangeEvent` | Se crea, cambia, duplica o borra un título. |

`ChannelMessageEvent`, `ChannelSwitchEvent`, `RuleMatchEvent` y `RuleReplaceEvent` también están en `dev.kaku.chatalyst.api` (antes de la API 3 de Chatalyst era `dev.chatalyst.api`). Si un evento es asíncrono, programa el acceso al mundo o a entidades en el planificador correcto.

```java
@EventHandler
public void onTitleUnlock(TitleUnlockEvent event) {
    getLogger().info(event.getPlayerId() + " unlocked " + event.getTitle().id());
}
```

## Parties para tu plugin

Añade tu propio grupo a los canales `Type: PARTY`. Regístralo en `onLoad()`, porque Chatalyst lee sus canales mientras arranca. Si lo registras más tarde, ejecuta `/cht reload`.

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

Devuelve todos los grupos del jugador. Dos jugadores comparten el canal cuando sus grupos coinciden en alguno, y una lista vacía significa que no tiene grupo. Se ejecuta en el hilo del propio jugador cada dos segundos más o menos, así que debe ser rápido. Añade `softdepend: [Chatalyst]` a tu `plugin.yml` y úsalo en `chat.yml`:

```yaml
Channels:
  List:
    claims:
      Type: PARTY
      Party: myplugin-claim
      Format: chat
```

## Consultas

`ChatalystApi.get()` también responde a esto, desde cualquier hilo:

| Método | Responde |
|---|---|
| `isMuted(UUID)` | El jugador no puede hablar, por un muteo de [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) o de otro plugin de muteos (`External_Mutes` en `integrations.yml`). |
| `isChatLocked()` | El chat está bloqueado con `/chatlock`. |
| `channelExists(String)` | Ese canal está cargado. |

## Eventos del chat

Todos se pueden cancelar.

| Evento | Cuándo |
|---|---|
| `PlayerMuteEvent` | Antes de que [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) mutee a un jugador. Lo lanza Chatalyst, así que necesita los dos plugins instalados. `getUntil()` vale `-1` si es permanente. |
| `PlayerMentionEvent` | Antes de avisar a un jugador mencionado. Cancelarlo quita el sonido. |
| `PrivateMessageEvent` | Antes de entregar un mensaje privado. |

## PlaceholderAPI

Los placeholders de Chatalyst funcionan en cualquier plugin que soporte PlaceholderAPI, y de forma nativa en TAB. La lista completa está en [Placeholders](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/placeholders.html).