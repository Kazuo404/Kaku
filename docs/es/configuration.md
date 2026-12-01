# Archivos de configuración

Dónde vive cada ajuste de Chatalyst, cómo se reparten los archivos por tema y cómo recargar, revisar y reparar tu configuración sin riesgos.

> [!NOTE]
> Cada plugin de la familia guarda sus ajustes en su propia carpeta. Lo que comparte toda la familia es de **Kaku**, el core gratuito: `plugins/Kaku/config.yml` (el [almacenamiento](storage.md)) y `plugins/Kaku/ranks.yml` (el [catálogo de rangos](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#el-catalogo-de-rangos)), que se recargan con `/kaku reload`. Los demás plugins tienen su propia carpeta y su propio comando de recarga (`plugins/Mamori/` y `/mamori reload`, `plugins/Ichiba/` y `/ichiba reload`...): mira [Gestionar la familia](family.md). El resto de esta página trata de **Chatalyst**, el plugin de chat, en `plugins/Chatalyst/`.

Chatalyst guarda sus ajustes en varios archivos YAML pequeños en lugar de un `config.yml` enorme. Cada archivo cubre un tema (chat, moderación, jugadores, red…), así que solo abres el del apartado que quieres cambiar, y cada opción lleva un comentario que explica para qué sirve.

Todos los archivos están en `plugins/Chatalyst/`. Se crean con valores por defecto comentados la primera vez que arranca el servidor, y las opciones nuevas se añaden solas cuando actualizas el plugin.

## Los archivos de un vistazo

| Archivo | Qué controla |
| --- | --- |
| `config.yml` | Clave de licencia, avisos de actualización, ajustes por grupo, idioma por defecto. El [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) ya no está aquí: tiene su propio archivo en `plugins/Mado/` |
| `chat.yml` | Formato del chat, canales, enrutador de canales, `/me`, `/say`, menciones, gramática, ocultar comandos del tabulador, mensajes vanilla con estilo, mensaje de comando desconocido, reemplazo de mensajes, marca del servidor (F3) |
| `moderation.yml` | Solo la moderación del chat: antispam, antibot, seguridad del chat, bloqueador de comandos, el registro del chat y los cooldowns de comandos. Los muteos, los puntos de advertencia, la [suite de staff](https://kazuo404.github.io/Chatalyst-source/mamori/es/staff-suite.html), los reportes y la detección del staff son de [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html), en `plugins/Mamori/` |
| `players.yml` | AFK, mensajes privados, correo, apodos, color de chat, `/itemname`, recién llegados, espía, [modo anónimo](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/anonymous.html), matrimonios, perfil de jugador |
| `bot.yml` | Anunciador automático y el [bot de respuestas automáticas](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/auto-responses.html) |
| `network.yml` | Peticiones de ayuda al staff, puente con el proxy, centro de administración de red, Redis |
| `integrations.yml` | Silencios externos, puente con DiscordSRV, chat de voz, PacketEvents, scripts, variables propias, comandos propios |
| `economy.yml` | `Trade_Plugins`: el anuncio de los mercados de otros plugins (AuctionHouse, QuickShop...). La casa de subastas y `/trade` están en el `market.yml` de Ichiba |
| `itemname-adornos.yml` | Adornos del menú para renombrar objetos |
| `rules.yml` | El [motor de reglas](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/rules-engine.html) (antipublicidad, antimayúsculas…) |
| `swear.yml` | El [filtro de groserías](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/chat-filter.html#filtro-de-groserias) |
| `messages.yml` | Mensajes de entrada, salida, expulsión y muerte, y el mensaje del día (`/motd`) |
| `formats/` | Un archivo por formato de chat (`chat.yml`, `spy.yml`…) |
| `lang/` | Todos los mensajes que ve el jugador, un archivo por idioma ([idiomas](localization.md)) |
| `protected-names.txt` | Lista compartida de nombres que nadie puede usar como apodo (el plugin la mantiene al día) |

Los registros de auditoría se guardan en `logs/`. Los datos de los jugadores los guarda Kaku, que tiene su propio `config.yml` en `plugins/Kaku/` (ver [almacenamiento](storage.md)).

> [!NOTE]
> La [casa de subastas y el intercambio](https://kazuo404.github.io/Chatalyst-source/ichiba/es/market.html), el [ranking de dinero](https://kazuo404.github.io/Chatalyst-source/ichiba/es/economy.html), las [cajas de regalo](https://kazuo404.github.io/Chatalyst-source/ichiba/es/gifts.html) y el [alquiler de ventajas](https://kazuo404.github.io/Chatalyst-source/ichiba/es/rentals.html) son parte de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html), otro plugin de la familia. Sus archivos están en `plugins/Ichiba/` (`config.yml` con `Balance_Top`, `market.yml` con `Market` y `Trade`, `gifts.yml`, `rentals.yml` y `lang/`) y se recargan con `/ichiba reload`, no con `/chatalyst reload`. Un servidor actualizado desde una versión anterior puede conservar `gifts.yml`, `rentals.yml` y las secciones `Balance_Top`, `Market` y `Trade` de `economy.yml` dentro de `plugins/Chatalyst/`: Chatalyst ya no los lee y no los borra. Ichiba los copió a su carpeta la primera vez que arrancó, y `/cht doctor` los señala.

> [!NOTE]
> La **tienda de objetos de un solo uso** y **Tebex** (rangos de pago, la tienda `/ranks`, las celebraciones de compra) son parte de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html). Sus archivos son `plugins/Ichiba/store.yml` y `plugins/Ichiba/tebex.yml`, y se recargan con `/ichiba reload`, no con `/chatalyst reload`. Un servidor actualizado desde una versión anterior puede conservar `store.yml` y la sección `Tebex` de `integrations.yml` dentro de `plugins/Chatalyst/`: Chatalyst ya no los lee y no los borra. Ichiba los importó la primera vez que arrancó, y `/cht doctor` los señala. Mira [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#donde-vive-cada-cosa).

> [!NOTE]
> El **catálogo de rangos** (`Rank_Catalog`) es de Kaku: vive en `plugins/Kaku/ranks.yml` y se recarga con `/kaku reload`, no con `/chatalyst reload`. Un servidor actualizado desde una versión anterior puede conservar la sección `Rank_Catalog` en `integrations.yml`: Chatalyst ya no la lee y no la borra. Kaku la copió la primera vez que arrancó. Mira [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#el-catalogo-de-rangos).

> [!NOTE]
> Los [sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html) (`/giveaway`, `/giveall` y `/streamgiveaway`) son parte de [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html), el plugin de eventos de la familia. Su archivo es `plugins/Matsuri/giveaway.yml` y se recarga con `/matsuri reload`. Un servidor actualizado desde una versión anterior puede conservar un `giveaway.yml` dentro de `plugins/Chatalyst/`: Chatalyst ya no lo lee y no lo borra. Matsuri lo copió a su carpeta la primera vez que arrancó.

> [!NOTE]
> Las [preguntas del chat](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html#preguntas-del-chat) y los [eventos programados](https://kazuo404.github.io/Chatalyst-source/matsuri/es/events.html) son parte de [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html), el plugin de eventos de la familia, igual que los [eventos en vivo](https://kazuo404.github.io/Chatalyst-source/matsuri/es/live-events.html). Sus archivos están en `plugins/Matsuri/` (`config.yml`, `chatgames.yml`, `events.yml`, `live-events.yml` y `lang/`) y se recargan con `/matsuri reload`, no con `/chatalyst reload`. Un servidor actualizado desde una versión anterior puede conservar `chatgames.yml` y `events.yml` dentro de `plugins/Chatalyst/`: Chatalyst ya no los lee y no los borra. Matsuri los copió a su carpeta la primera vez que arrancó.

> [!NOTE]
> El tabulador, los [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html) y los [tags, títulos y efectos de rango animados](https://kazuo404.github.io/Chatalyst-source/kanban/es/tags.html) son parte de [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html). Sus archivos están en `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` en `config.yml`, y `lang/`) y se recargan con `/kanban reload`, no con `/chatalyst reload`. Un servidor actualizado desde una versión anterior puede conservar `nametag.yml`, `tags.yml`, `tagfx.yml` y la sección `Tag` de `players.yml` dentro de `plugins/Chatalyst/`: Chatalyst ya no los lee y no los borra. Kanban los copió a su carpeta la primera vez que arrancó, y `/cht doctor` los señala. Los demás archivos de Kanban (scoreboard, bossbar y actionbar, MOTD de la lista de servidores, hologramas, carteles con colores y resource pack) están en [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html#sus-archivos).

> [!NOTE]
> El [bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) es parte de Hashi y el [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) es parte de Mado, otros dos plugins de la familia. Sus ajustes están en `plugins/Hashi/config.yml` y `plugins/Mado/config.yml`, y se recargan con `/hashi reload` y `/mado reload`. El staff sigue entrando al panel con `/chatalyst panel`.

> [!TIP]
> Una sección vive siempre en el mismo archivo. Si no sabes dónde está una opción, busca su nombre en todos los `.yml`: aparece en uno solo.

## config.yml

`config.yml` solo guarda los ajustes básicos. Este es el archivo real (con los comentarios recortados):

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

El archivo también tiene `Config_Version`. El plugin lo usa para añadir las opciones nuevas al actualizar: no lo edites.

> [!NOTE]
> La sección `Database` ya no está en este archivo. El almacenamiento es de Kaku y sus ajustes están en `plugins/Kaku/config.yml`; se recargan con `/kaku reload`, no con `/chatalyst reload`. Un servidor actualizado desde Chatalyst 1.0.0 puede conservar aquí su sección `Database` antigua: Kaku la copió a su propio archivo la primera vez que arrancó, y desde entonces Chatalyst la ignora y no la borra. Mira [almacenamiento](storage.md#actualizar-desde-chatalyst-100).

| Opción | Por defecto | Qué hace |
| --- | --- | --- |
| `License.Key` | `""` | Déjalo vacío si lo compraste en BuiltByBit. Solo para claves que da el autor (ver [Licencia y activación](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html)) |
| `Permissions_List.Grant_Command` | comando de LuckPerms | Lo que se escribe en tu chat al hacer clic en un permiso de `/chatalyst permissions`. `{permission}` es el nodo |
| `Updates.Check` | `true` | Busca una versión nueva al arrancar. `false` apaga la comprobación. No descarga nada |
| `Updates.Url` | `""` | Tu propia URL que devuelve la última versión en texto (`1.2.0`) o JSON (`{"version":"1.2.0"}`). Vacía usa BuiltByBit en las copias de BuiltByBit; las demás copias no comprueban nada |
| `Updates.Notify_Admins` | `true` | Avisa a los admins de la versión nueva al entrar |
| `Updates.Download_Url` | `""` | Enlace opcional que aparece en el aviso |
| `Groups.Enabled` | `true` | Activa o desactiva los ajustes por grupo |
| `Groups.List` | `{}` | Ajustes por rango, según el grupo principal de LuckPerms (o Vault si no hay LuckPerms) |
| `Locale` | `en_US` | Idioma por defecto de la consola, los anuncios y los clientes sin archivo propio |
| `Auto_Detect_Language` | `true` | Cada jugador ve los mensajes en el idioma de su cliente |
| `Commands_Owned_Elsewhere` | `[]` | Nombres de comando que dejas a otro plugin a propósito, como `msg` si los mensajes privados los lleva otro plugin. El aviso de arranque deja de listarlos; `/chatalyst doctor` los sigue mostrando |

### Ajustes por grupo

`Groups.List` permite que un rango use otro formato de chat u otro retraso del antispam. Solo afecta a los grupos de la lista; el resto usa los ajustes generales.

```yaml
Groups:
  Enabled: true
  List:
    vip:
      Format: chat-vip          # formats/chat-vip.yml
      Chat_Delay_Seconds: 0     # sin espera entre mensajes
    default:
      Chat_Delay_Seconds: 3
```

`Format` solo se aplica a los canales que usan el formato de chat base; los canales de staff o de comercio mantienen el suyo. `Chat_Delay_Seconds` sustituye el retraso del [antispam](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/chat-filter.html#antispam) para ese grupo.

## Aplicar los cambios

La mayoría de los cambios se aplican con:

```text
/chatalyst reload
```

`/cht` es la forma corta de `/chatalyst`. La recarga cambia toda la configuración de golpe, así que un mensaje enviado durante la recarga usa los ajustes viejos o los nuevos, nunca una mezcla.

`/chatalyst reload` recarga solo Chatalyst, y termina avisándote de que `/kaku reload all` recarga toda la familia (Kaku y todos los plugins que estén en marcha, Mado el último). Mira [Gestionar la familia](family.md#recargar).

Esta recarga no toca el almacenamiento. Sus ajustes (`Database`) están en `plugins/Kaku/config.yml` y se aplican con `/kaku reload`; algunos necesitan reiniciar el servidor (ver [almacenamiento](storage.md#recargar-y-reiniciar)).

## Revisar la configuración

| Comando | Qué hace |
| --- | --- |
| `/chatalyst doctor` | El doctor de toda la familia (el mismo que `/kaku doctor`): lee los archivos de cada plugin y enumera los problemas, como materiales inválidos, IDs mal puestos, textos demasiado largos y valores que faltan. Mira [Gestionar la familia](family.md#kaku-doctor) |
| `/chatalyst doctor discord` | Es lo mismo que `/hashi doctor`: pregunta a Discord si el bot tiene los permisos, la posición de rol y los intents que necesita. Necesita tener Hashi instalado |
| `/chatalyst features` | Muestra qué funciones están activas y, de cada una apagada, la opción y el archivo exactos que la encienden |
| `/chatalyst permissions [categoría] [página]` | Lista todos los permisos por categoría; al hacer clic en uno se escribe el comando para darlo |

Todos necesitan `chatalyst.admin` (op por defecto).

## Actualizaciones y autorreparación

Al instalar una versión nueva, Chatalyst añade las opciones nuevas a tus archivos y conserva tus valores y comentarios. Nunca tienes que borrar un archivo para conseguir un ajuste nuevo.

Si un archivo tiene un error de sintaxis YAML (una comilla sin cerrar, una sangría mal puesta), el plugin no se cae:

- Con `config.yml` guarda tu archivo roto como `config-broken-<fecha>.yml`, arranca con los valores por defecto, rescata tu clave de licencia para que el servidor siga arrancando e imprime en consola la línea exacta del problema.
- Con los demás archivos guarda una copia como `<archivo>.broken-<fecha>.bak` y carga la versión por defecto de ese archivo.

Corrige la línea en la copia, vuelve a ponerla en su sitio y ejecuta `/chatalyst reload`.

> [!WARNING]
> Haz siempre una copia de tu configuración antes de cambios grandes. La copia automática te protege de errores de sintaxis, no de un valor que hayas cambiado por error.

## Funciones opcionales

Chatalyst es ante todo un plugin de chat. Una instalación nueva enciende el chat: formatos, canales, menciones, mensajes privados, filtros del chat, reglas, mensajes de entrada y salida y el registro de chat. Todo lo demás es un extra opcional que viene apagado, para que solo tengas en marcha lo que uses.

Ejecuta `/cht features` para ver qué está encendido y qué está apagado. De cada función apagada enseña el ajuste y el archivo exactos. Ponlo en `true` y ejecuta `/cht reload`. Algunas funciones necesitan reiniciar.

| Extra | Ajuste | Archivo |
|---|---|---|
| AFK | `Afk.Enabled` | `players.yml` |
| Correo | `Mail.Enabled` | `players.yml` |
| Renombrar objetos | `Item_Name.Enabled` | `players.yml` |
| Perfil de jugador | `Profile.Enabled` | `players.yml` |
| Modo anónimo | `Anonymous.Enabled` | `players.yml` |
| Anunciador | `Announcer.Enabled` | `bot.yml` |
| Respuestas automáticas | `Auto_Responses.Enabled` | `bot.yml` |
| Bloqueador de comandos | `Command_Blocker.Enabled` | `moderation.yml` |
| Menciones al staff | `Staff_Mentions.Enabled` | `network.yml` |
| Entradas vistosas | `Join.Fancy.Enabled` | `messages.yml` |
| Efectos de muerte | `Death.Effects.Enabled` | `messages.yml` |
| Scripting | `Scripting.Enabled` | `integrations.yml` |
| Panel web (Mado) | `Panel.Enabled` | `plugins/Mado/config.yml` |

Las entradas vistosas, los efectos de muerte y el panel web no salen en `/cht features`: actívalos en el archivo que indica la tabla.

`/cht features` también lista los extras que ya venían apagados, como la voz por proximidad y los scripts. Actualizar nunca cambia estos interruptores en un servidor ya instalado. No lista el bot de Discord, que se enciende en `plugins/Hashi/` (mira `/hashi status`), ni el tab, los nametags, los tags y títulos, el scoreboard, el MOTD, la bossbar ni la actionbar, que se configuran en `plugins/Kanban/`, ni la casa de subastas, el intercambio, el ranking de dinero, las cajas de regalo, el alquiler de ventajas ni la tienda, que se encienden en `plugins/Ichiba/`, ni las preguntas del chat ni los sorteos, que se encienden en `plugins/Matsuri/`, ni la suite de staff, los reportes, los puntos de advertencia y la detección del staff, que se encienden en `plugins/Mamori/`: ver [Activa los extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/features.html).

## Límites

- YAML es estricto con la sangría: usa espacios, nunca tabuladores.
- Algunos textos van en pareja (`Message` / `Message_es`). Los idiomas extra que añadas en `lang/` ven la parte en inglés de esas parejas; todo lo que está en `lang/` se puede traducir por completo (ver [idiomas](localization.md)).
- Los [comandos propios](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/custom-commands.html) se aplican al recargar, también los nuevos y los borrados.