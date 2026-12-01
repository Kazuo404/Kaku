# Actualizar

Actualiza Chatalyst cambiando el jar. Tus ajustes se conservan y las opciones nuevas se añaden solas.

Actualizar Chatalyst es cambiar el jar. Tu configuración, los datos de los jugadores y las funciones que encendiste se conservan. Las opciones nuevas de cada actualización se añaden solas a tus archivos.

## Actualiza en tres pasos

1. Para el servidor.
2. Cambia el antiguo `Chatalyst-<versión>.jar` de `plugins/` por el nuevo. Borra el viejo para que solo quede un jar de Chatalyst.
3. Arranca el servidor y busca el banner de Chatalyst en la consola.

> [!WARNING]
> Un jar nuevo siempre necesita reiniciar del todo. `/cht reload` solo vuelve a leer los archivos YAML; no puede cargar código nuevo.

## Qué pasa con tus archivos

- Cada archivo tiene una versión interna (`Config_Version` en `config.yml`). Al arrancar, Chatalyst añade las opciones nuevas de esta versión y conserva todos los valores que cambiaste. No edites ni borres `Config_Version`.
- Los interruptores de las funciones opcionales nunca se cambian. Si dejaste el correo apagado, sigue apagado después de actualizar.
- Los datos de los jugadores (apodos, correo, muteos, avisos, títulos) se quedan como estaban.

Las entradas de fábrica que borraste de un archivo siguen borradas después de actualizar y de reiniciar.

## Actualizar a la 2.0.0

Actualiza Kaku y todos los plugins de la familia a la 2.0.0 a la vez.

Chatalyst 2.0.0 retira tres funciones:

| Retirada | Qué pasa en tu servidor |
|---|---|
| Libros del servidor (`/book`) | Desaparecen el comando y sus permisos (`chatalyst.command.book`, `chatalyst.book.admin`). `Actions.Open_Book` en una regla ya no hace nada. |
| Traducción del chat en vivo | Cada jugador lee el chat tal como se escribió. `/toggle translate` desaparece. |
| Candados de cofres (`/candado`, `/lock`) | **Los cofres que tenían candado se quedan sin protección.** Desaparecen los permisos `chatalyst.command.lock` y `chatalyst.lock.bypass`. |

> [!WARNING]
> Si tus jugadores dependían de los candados, prepara un plugin de protección **antes** de arrancar el servidor con la 2.0.0.

Tus archivos se quedan en el disco: `books.yml`, `chestlocks.yml` y la sección `Translation` de `integrations.yml` no se borran ni se cambian, y Chatalyst ya no los lee. La primera vez que arranca, la consola dice cuáles ha encontrado. Puedes borrarlos cuando quieras.

- **Revisa tus propios comandos.** Un [comando personalizado](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/custom-commands.html), un comando de [jugadores nuevos](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/newcomers.html) o la acción de una regla que ejecute `book ...` deja de funcionar. Quítalo o cámbialo.
- **Los [comandos personalizados](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/custom-commands.html) se quedan.** No cambia nada en ellos.
- **Tus archivos de idioma se conservan tal cual**, así que la descripción de algún menú de una instalación anterior puede seguir nombrando los libros o la traducción.

## Actualizar a la 1.0.1

- **Los colores nuevos son solo para instalaciones nuevas.** Los mensajes de fábrica ahora usan blanco, gris y los colores normales de Minecraft. Tu servidor conserva sus archivos tal cual. Para estrenar el aspecto nuevo en un archivo, cámbiale el nombre (por ejemplo `formats/chat.yml` a `chat.yml.old`) y reinicia: se crea una copia nueva. Pasa tus cambios desde el antiguo.
- **Actualiza todos los servidores de una red.** Los [privados entre servidores](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/private-messages.html#entre-servidores) son nuevos, así que todos necesitan esta versión.
- **Los jugadores silenciados** ya no pueden hablar por `/sc`, `/channel send` ni `/minecraft:me`.
- **Nuevo:** el [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) (apagado hasta que lo enciendas), `/giveall` para repartir un premio a todos en [sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html) (los sorteos ahora están en Matsuri, mira más abajo), y tickets que se pueden pasar a un rango superior, ver [Reportes](https://kazuo404.github.io/Chatalyst-source/mamori/es/reports.html).

## La familia ahora trabaja en conjunto

Actualiza Kaku y los plugins de la familia a la vez, para que todos se apunten a la nueva recepción. Nada cambia en tus archivos. Lo que es distinto:

- **`/kaku` es la recepción.** Enseña qué plugins están en marcha, sus comandos, un doctor y la recarga de toda la familia. Mira [Gestionar la familia](family.md). Después de actualizar, ejecuta `/kaku` y comprueba que cada plugin dice `en marcha`.
- **`/cht help` y `/cht doctor` son los de toda la familia**, no solo los de Chatalyst. Cada persona ve solo los comandos que puede usar.
- **`/cht reload` recarga solo Chatalyst**, y al terminar dice que `/kaku reload all` lo recarga todo. Ya no recarga el panel web: Mado se recarga como plugin propio, siempre el último.
- **El botón "Reload configuration" del panel web recarga toda la familia**, una línea por plugin.
- **Un solo comando de almacenamiento.** `/cht storage` y `/kaku storage` son el mismo comando con un solo candado, y después de importar cada plugin de la familia refresca sus datos. Mira [Almacenamiento](storage.md#pasar-de-yaml-a-una-base-de-datos).
- **Si Ichiba no arranca, tus compras de Tebex se guardan** y se entregan cuando arranque. Mira [Gestionar la familia](family.md#tus-compras-de-tebex-no-se-pierden).
- **Un módulo que falla no tumba el plugin.** En Ichiba o Matsuri solo se apaga ese módulo, y `/kaku status` lo dice. Mira los [módulos aislados](family.md#modulos-aislados).

## Todos los jars de la familia en la misma versión

Desde esta versión, Kaku y cada plugin de la familia se actualizan **a la vez**: un plugin de una descarga anterior no arranca con el Kaku nuevo (ni al revés). La consola dice qué jar es el viejo. Tus archivos, datos y permisos no cambian.

Si escribiste un plugin propio contra la API, los nombres de los paquetes cambiaron: `dev.chatalyst.api` ahora es `dev.kaku.chatalyst.api` (API 3 de Chatalyst) y la de títulos está en `dev.kaku.core.api` (API 4 de Kaku). Vuelve a compilarlo con los jars nuevos. Mira [API](api.md).

## Actualizar desde Chatalyst 1.0.0: el almacenamiento pasa a Kaku

La sección `Database` (YAML, SQLite o MySQL) estaba en `plugins/Chatalyst/config.yml`. Ahora el almacenamiento es de Kaku y sus ajustes están en `plugins/Kaku/config.yml`. Actualiza Kaku y Chatalyst a la vez y reinicia. Entonces:

- **El primer arranque importa tus ajustes.** Kaku copia la sección `Database` entera de `plugins/Chatalyst/config.yml` a `plugins/Kaku/config.yml` y deja `plugins/Kaku/.imported-from-chatalyst`. La consola dice `Imported the Database section from plugins/Chatalyst/config.yml into plugins/Kaku/config.yml.` y el resto de la línea explica que no se borró nada. Ocurre una sola vez.
- **No se mueve nada.** Tus datos se quedan en `plugins/Chatalyst/data`, y Kaku escribe esa carpeta en `Database.Data_Folder`. Solo un servidor totalmente nuevo usa `plugins/Kaku/data`. Tampoco se borra nada de `plugins/Chatalyst/`.
- **La copia vieja se ignora desde entonces.** Edita `plugins/Kaku/config.yml` y ejecuta `/kaku reload`. Si la sección vieja del `config.yml` de Chatalyst es distinta, Kaku te avisa; puedes borrarla cuando quieras, no hace nada.
- **`/chatalyst reload` ya no reconecta la base de datos.** Usa `/kaku reload`. `/chatalyst storage` y `/kaku storage` son el mismo comando: lo puede usar quien tenga `chatalyst.admin` o `kaku.admin`.
- **Si Kaku no puede abrir el almacenamiento, no arranca, y no arranca ningún plugin de la familia.** Eso incluye la primera importación cuando `plugins/Chatalyst/config.yml` no se puede leer: Kaku no va a adivinar dónde están tus datos. No borres `plugins/Kaku/config.yml`: si lo haces y la copia de Chatalyst dice MySQL o SQLite, Kaku se niega a arrancar hasta que lo restaures o borres `plugins/Kaku/.imported-from-chatalyst` para importar de nuevo.

Los detalles, con las líneas exactas de la consola, están en [Almacenamiento y base de datos](storage.md#actualizar-desde-chatalyst-100). Si Kaku no arranca, mira [Problemas comunes](troubleshooting.md#kaku-no-arranca).

## Funciones que pasan a otro plugin de la familia

Algunas funciones que antes eran parte de Chatalyst viven ahora en su propio plugin de la familia:

| Función | Ahora en | Su carpeta |
|---|---|---|
| [Casa de subastas e intercambio](https://kazuo404.github.io/Chatalyst-source/ichiba/es/market.html) (`/ah`, `/trade`), [ranking de dinero](https://kazuo404.github.io/Chatalyst-source/ichiba/es/economy.html), [cajas de regalo](https://kazuo404.github.io/Chatalyst-source/ichiba/es/gifts.html), [alquiler de ventajas](https://kazuo404.github.io/Chatalyst-source/ichiba/es/rentals.html) | [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html) | `plugins/Ichiba/` |
| La [tienda de objetos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html) (rangos de pago, `/ranks`, celebraciones de compra) | [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html) | `plugins/Ichiba/` (`store.yml`, `tebex.yml`) |
| El [catálogo de rangos](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#el-catalogo-de-rangos) (`Rank_Catalog`) | Kaku | `plugins/Kaku/ranks.yml` |
| [Preguntas del chat](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html#preguntas-del-chat), [sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html) (`/giveaway`, `/giveall`, `/streamgiveaway`), [eventos programados](https://kazuo404.github.io/Chatalyst-source/matsuri/es/events.html) | [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html) | `plugins/Matsuri/` |
| [Tabulador, nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html), [tags, títulos y efectos de rango animados](https://kazuo404.github.io/Chatalyst-source/kanban/es/tags.html) (`/tag`, `/tagcontador`), [carteles flotantes y carteles de colores](https://kazuo404.github.io/Chatalyst-source/kanban/es/signs.html) (`/cartel`) | [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) | `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `holograms.yml`, `signs.yml`, `data/`, `images/`) |
| El [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) (`Panel` de `config.yml`, el registro de actividad y las texturas) | [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html) | `plugins/Mado/` |
| El [bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) (la sección `Discord`, con el token del bot) | Hashi | `plugins/Hashi/config.yml` |
| La moderación del staff: [muteos, baneos y puntos de advertencia](https://kazuo404.github.io/Chatalyst-source/mamori/es/punishments.html), la [suite de staff](https://kazuo404.github.io/Chatalyst-source/mamori/es/staff-suite.html) (`/staff`, congelar, vanish...), los [reportes y tickets](https://kazuo404.github.io/Chatalyst-source/mamori/es/reports.html), la detección (x-ray, autoclick, vigilancia de objetos, antiexploit, registro de objetos del staff), los registros de contenedores y de combate y la seguridad del staff | [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) | `plugins/Mamori/` (`staff.yml`, `detection.yml`, `reports.yml`) |

Para seguir usándolas, añade `Ichiba-<versión>.jar`, `Matsuri-<versión>.jar`, `Kanban-<versión>.jar`, `Mado-<versión>.jar`, `Hashi-<versión>.jar` y/o `Mamori-<versión>.jar` a `plugins/`, junto a Kaku y Chatalyst. Chatalyst ya no ejecuta estas funciones y `/chatalyst reload` ya no las recarga. Usa `/ichiba reload`, `/matsuri reload`, `/kanban reload`, `/mado reload`, `/hashi reload` y `/mamori reload` en su lugar.

**Tus ajustes se vienen contigo.** La primera vez que Ichiba, Matsuri o Mado arranca junto a `plugins/Chatalyst/`, copia a su propia carpeta lo que tenías allí: los archivos enteros (`gifts.yml`, `rentals.yml`, `chatgames.yml`, `events.yml`, `giveaway.yml`) tal cual, con tus comentarios, las secciones `Balance_Top`, `Market` y `Trade` de `economy.yml`, tu ajuste de idioma y tus textos de `lang/`. De `plugins/Chatalyst/` no se borra nada. A partir de ahí cada plugin solo lee su propia carpeta. Tu configuración de LuckPerms sigue funcionando: cada plugin tiene permisos nuevos que empiezan por su propio nombre (`ichiba.*`, `matsuri.*`, `kanban.*`, `mado.*`, `hashi.*`, `mamori.*`), y los antiguos `chatalyst.*` siguen valiendo como alias.

### Los sorteos pasan a Matsuri

Los sorteos (`/giveaway`), el premio para todos (`/giveall`) y el sorteo de streamer (`/streamgiveaway`) son ahora parte de Matsuri. Matsuri necesita Kaku y no necesita Chatalyst. Si los usabas, añade `Matsuri-<versión>.jar` junto a Kaku. Después:

- **Configuración:** está en `plugins/Matsuri/giveaway.yml`, ya no en `plugins/Chatalyst/giveaway.yml`. Recarga con `/matsuri reload`, no con `/cht reload`.
- **El primer arranque trae tu trabajo, una sola vez.** Matsuri copia tu `plugins/Chatalyst/giveaway.yml` y los textos de sorteos que cambiaste en `plugins/Chatalyst/lang/`, y deja `plugins/Matsuri/.imported-giveaways-from-chatalyst`. También pasa en un servidor donde Matsuri ya funcionaba. De `plugins/Chatalyst/` no se borra nada.
- **Permisos:** los nombres nuevos empiezan por `matsuri.` (`matsuri.command.giveaway...`, `matsuri.giveaway...`, `matsuri.command.giveall...`, `matsuri.giveall...`). Los antiguos `chatalyst.command.giveaway...`, `chatalyst.giveaway...`, `chatalyst.command.giveall...` y `chatalyst.giveall...` siguen valiendo como alias, así que tu configuración de LuckPerms sigue funcionando.
- **Los premios de rango o de tienda** siguen saliendo de la tienda, que ahora es de Ichiba, cuando Ichiba está instalado. Sin Ichiba, un premio de rango se da directamente en LuckPerms con el nombre del grupo.
- **Lo guardado se queda donde estaba.** Los premios en juego, el historial y los depósitos del sorteo de streamer viven en el almacenamiento común de Kaku. No se mueve nada.

Los detalles están en [Sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html) y [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html#si-vienes-de-un-chatalyst-antiguo).

### La casa de subastas y el intercambio pasan a Ichiba

`/ah` (casa de subastas, también `/auctionhouse`, `/subastas`, `/subasta`) y `/trade` (intercambio directo, también `/intercambio`, `/intercambiar`) son ahora parte de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html). Ichiba necesita Kaku y no necesita Chatalyst. Si los usabas, añade `Ichiba-<versión>.jar` junto a Kaku. Después:

- **Configuración:** las secciones `Market` y `Trade` están en `plugins/Ichiba/market.yml` (las dos apagadas de fábrica). Después de editar, ejecuta `/ichiba reload`. `/chatalyst reload` ya no recarga el mercado.
- **Lo que se queda en Chatalyst:** `Trade_Plugins`, el anuncio en el chat de los mercados de *otros* plugins (AuctionHouse, QuickShop...), sigue en `plugins/Chatalyst/economy.yml`.
- **El primer arranque trae tu trabajo, una sola vez.** Ichiba copia `Market` y `Trade` de `plugins/Chatalyst/economy.yml` (o de un `config.yml` o `moved-out.yml` antiguos) y los textos del mercado que cambiaste en `plugins/Chatalyst/lang/`, y deja `plugins/Ichiba/.imported-market-from-chatalyst`. La consola dice:

```text
Imported your auction house and trade settings from plugins/Chatalyst into plugins/Ichiba: Market (economy.yml), Trade (economy.yml), market texts in 1 language file(s). Nothing was removed from plugins/Chatalyst.
```

- **Permisos:** los nombres nuevos son `ichiba.command.market`, `ichiba.command.trade`, `ichiba.market.admin`, `ichiba.market.bypasslimit`, `ichiba.market.manage`, `ichiba.market.reconcile`, `ichiba.market.highlight.vip`, `ichiba.market.highlight.mvp` e `ichiba.market.limit.<n>`. Los antiguos `chatalyst.*` (`chatalyst.command.market`, `chatalyst.market.admin`, `chatalyst.market.limit.<n>`...) siguen valiendo como alias, así que tu configuración de LuckPerms sigue funcionando.
- **Lo guardado se queda donde estaba.** Las subastas abiertas, el alijo (`/ah claim`) y el historial viven en el almacenamiento común de Kaku. No se mueve nada.
- **Sin Chatalyst** `/ah` y `/trade` funcionan: los anuncios van a todos los jugadores y no hay tarjetas de Discord. Con Chatalyst, van a sus canales `trade` y `auction`, y con Hashi las ventas llegan a Discord.

Los detalles están en [Mercado e intercambios](https://kazuo404.github.io/Chatalyst-source/ichiba/es/market.html) y [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html#si-vienes-de-un-chatalyst-antiguo).

### El catálogo de rangos ahora es de Kaku

`Rank_Catalog`, la lista de tus rangos con su grupo de LuckPerms, su rol de Discord y sus datos de Tebex, vive ahora en **`plugins/Kaku/ranks.yml`**, con las mismas claves por rango (`LuckPerms_Group`, `Discord_Role_Id`, `Discord_Priority`, `Discord_Control`, `Tebex_Enabled`, `Tebex_Duration`, `Presentation`, `Shop`). Lo lee Kaku, así que la sincronización de rangos con Discord, la tienda y Tebex de Ichiba, y los premios de rango de los sorteos de Matsuri (que ahora dan el grupo correcto aunque no haya Chatalyst) usan el mismo catálogo.

- **Recarga** con `/kaku reload`. Dice `Ranks: ranks.yml was reloaded (N rank(s)).`
- **El primer arranque lo trae, una sola vez.** Kaku copia el catálogo de `plugins/Chatalyst/integrations.yml` (o de un `config.yml` o `moved-out.yml` antiguos) y deja `plugins/Kaku/.imported-ranks-from-chatalyst`. La consola dice:

```text
Imported the rank catalog (2 rank(s)) from plugins/Chatalyst/integrations.yml into plugins/Kaku/ranks.yml. Nothing was removed from plugins/Chatalyst; from now on the ranks live in Kaku's file (/kaku reload).
```

- **Un error de sintaxis no pierde tus rangos.** Si `ranks.yml` tiene un error de sintaxis YAML, Kaku sigue con el catálogo anterior y `/kaku reload` dice `... has a YAML syntax error: ... The previous catalog stays in use.`
- **Si el archivo de Chatalyst no se puede leer**, Kaku arranca sin catálogo, lo dice como SEVERE en la consola y lo reintenta en cada arranque y en `/kaku reload`. Mientras el catálogo está vacío Tebex rechaza las entregas, por eso avisa. Arregla el archivo y ejecuta `/kaku reload`.
- **El editor de la celebración de compra** (`/ichiba tebex gui`) guarda lo de cada rango en `plugins/Kaku/ranks.yml`. El diseño global se guarda en `Tebex.Presentation` de `plugins/Ichiba/tebex.yml`.

Los detalles están en [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#el-catalogo-de-rangos) y [Bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html#sincronia-de-rangos).

### La tienda y Tebex ahora son de Ichiba

La tienda de objetos de un solo uso (`Store`, `Store_Catalog`, `Store_Sections`), Tebex (rangos de pago, la tienda `/ranks` y las celebraciones de compra) y sus comandos `/store` y `/ranks` ahora son parte de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html). Ichiba necesita Kaku y no necesita Chatalyst. Si vendes con ellos, añade `Ichiba-<versión>.jar` junto a Kaku. Después:

- **Ajustes:** la tienda de objetos está en `plugins/Ichiba/store.yml` y Tebex en `plugins/Ichiba/tebex.yml`, los dos apagados de fábrica. Tras editar, ejecuta `/ichiba reload`. `/chatalyst reload` ya no los recarga. El catálogo de rangos sigue en `plugins/Kaku/ranks.yml`.
- **El primer arranque trae tu trabajo, una sola vez.** Ichiba copia el `store.yml` de `plugins/Chatalyst/` tal cual, con tus comentarios; la sección `Tebex` de `integrations.yml` (o de un `config.yml` o `moved-out.yml` antiguo) a `tebex.yml`; y los textos de la tienda que cambiaste en `plugins/Chatalyst/lang/`. Deja `plugins/Ichiba/.imported-store-from-chatalyst` (y `.chatalyst-store-import-pending` mientras quede una parte por reintentar). La consola dice:

```text
Imported your store and Tebex settings from plugins/Chatalyst into plugins/Ichiba: store.yml, Tebex (integrations.yml), ... Nothing was removed from plugins/Chatalyst.
```

- **Si un archivo no se puede leer** (un error de YAML en `store.yml`, por ejemplo), la consola dice que el catálogo que tenías **no** está activo, Ichiba no lo sustituye por el de fábrica y lo reintenta en el siguiente arranque. Arregla el archivo en `plugins/Chatalyst/` y reinicia.
- **Tus comandos de Tebex siguen funcionando.** `chatalyst store give ...` y `chatalyst tebex grant ...` siguen valiendo en tu panel de Tebex: con Chatalyst los atiende su puente; sin él, Ichiba (`Chatalyst is not installed: /chatalyst store|tebex ... is answered by Ichiba, so the commands in your Tebex panel keep working.`). Los paquetes nuevos deberían usar `ichiba store give ...` y `ichiba tebex grant ...`.
- **Una compra que llega con la tienda sin arrancar se guarda, nunca se pierde.** Mira [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#una-compra-que-llega-sin-tienda-en-marcha).
- **Permisos:** los nombres nuevos son `ichiba.command.ranks`, `ichiba.command.store`, `ichiba.admin.store`, `ichiba.admin.tebex`, `ichiba.admin.tebex.presentation` e `ichiba.sign.shop`. Los antiguos `chatalyst.*` (`chatalyst.command.ranks`, `chatalyst.command.store`, `chatalyst.admin.store`, `chatalyst.admin.tebex`, `chatalyst.admin.tebex.presentation`, `chatalyst.sign.shop`) siguen valiendo como alias, así que tu configuración de LuckPerms sigue funcionando.
- **Lo guardado se queda donde estaba.** Los derechos de Tebex, las entregas pendientes y el historial viven en el almacenamiento común de Kaku. No se mueve nada. Un cartel de tienda puesto antes sigue funcionando.
- **La parte de Discord es de Hashi:** el vínculo de cuentas de Discord, la sincronía de rangos con Discord, el premio por vincular (`Discord.Linking.Reward.Product`) y por impulsar (`Discord.Boost.Product`), y la puerta de vínculo obligatorio para compradores se ajustan en `plugins/Hashi/config.yml`. Los dos premios nombran un producto de la tienda de Ichiba por su id: sin Ichiba no hay tienda y el premio espera.

Los detalles están en [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#si-vienes-de-un-chatalyst-antiguo) e [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html#la-tienda-y-tebex).

### El panel web ahora es de Mado

El panel web es ahora el plugin **[Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html)**. Mado necesita Kaku y no necesita Chatalyst, pero las sanciones y los reportes que enseña salen de [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) y el chat de Chatalyst, así que consérvalos. Si usabas el panel y actualizas Chatalyst sin añadir Mado, el panel desaparece: `/chatalyst panel` responde que no hay panel web en el servidor hasta que pongas `Mado-<versión>.jar` en `plugins/`.

- **Ajustes:** están en `plugins/Mado/config.yml`, ya no en la sección `Panel` de `plugins/Chatalyst/config.yml`. Recarga con `/mado reload`, no con `/cht reload`.
- **El primer arranque trae tu trabajo, una vez.** Mado copia la sección `Panel` (con la clave de servicio y el secreto de Discord), tu ajuste de idioma, el registro de actividad (`panel-audit.log`), las texturas que ya habías descargado (`panel-textures/`) y los textos del panel que cambiaste en `plugins/Chatalyst/lang/`. De `plugins/Chatalyst/` no se borra nada. La consola dice (en inglés, tal cual):

```text
Imported what you had set up for the web panel in plugins/Chatalyst into plugins/Mado: Panel (config.yml), language (config.yml), panel-audit.log, panel-textures, texts in 1 language file(s). Nothing was removed from plugins/Chatalyst; from now on Mado only reads its own folder.
```

- **Si una parte falla** (un error de YAML en `config.yml`, por ejemplo), Mado arranca con su archivo de fábrica, la consola dice cuál, y el siguiente arranque lo reintenta. Las marcas son `.imported-from-chatalyst` y `.chatalyst-import-pending` en `plugins/Mado/` (mira [las marcas de la importación](#las-marcas-de-la-importacion)).
- **El staff entra igual.** `/chatalyst panel` sigue dando el código, y también `/mado panel`. Los permisos ahora son `mado.panel`, `mado.panel.features`, `mado.panel.live`, `mado.panel.alerts`, `mado.panel.audit`, `mado.panel.offline` y `mado.panel.console`; los antiguos `chatalyst.panel...` siguen valiendo como alias. Mado añade `mado.admin` para `/mado reload`.
- **Lo que se queda en Chatalyst:** los comandos que dan el código. `Staff_Activity` (las horas de servicio que enseña el panel) es ahora de Mamori, en `plugins/Mamori/staff.yml`.

Los detalles están en [Panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) y [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html#si-vienes-de-un-chatalyst-antiguo).

### El bot de Discord ahora es de Hashi

El bot de Discord es ahora el plugin **Hashi** (mira [Bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html)). Hashi necesita Kaku y no necesita Chatalyst: con Chatalyst instalado el bot también enseña tus canales de chat, sanciones y reportes. Si usabas el bot y actualizas Chatalyst sin añadir Hashi, el bot desaparece: pon `Hashi-<versión>.jar` en `plugins/`.

- **Ajustes:** están en la sección `Discord` de `plugins/Hashi/config.yml`, ya no en el `integrations.yml` de Chatalyst. Recarga con `/hashi reload`, no con `/cht reload`.
- **El primer arranque trae tu trabajo, una sola vez.** Hashi copia la sección `Discord` (con el token del bot) de `plugins/Chatalyst/integrations.yml` (o de un `config.yml` o `moved-out.yml` antiguos), los textos de Discord que cambiaste en `plugins/Chatalyst/lang/` y, si tenías uno, el archivo del emisor de licencias. De `plugins/Chatalyst/` no se borra nada. Si algo no se puede leer, Hashi lo reintenta en el siguiente arranque (las marcas están en [las marcas de la importación](#las-marcas-de-la-importacion)).
- **Permisos:** los nombres nuevos son `hashi.command.discord`, `hashi.discord.exempt` y `hashi.discord.mention`; los antiguos `chatalyst.command.discord`, `chatalyst.discord.exempt` y `chatalyst.discord.mention` siguen valiendo como alias. Hashi añade `hashi.admin` para `/hashi status`, `/hashi doctor` y `/hashi reload`.
- **Prueba la conexión** con `/hashi doctor`. `/chatalyst doctor discord` es un atajo hacia él.

### Los tags, títulos y efectos ahora son de Kanban

El catálogo de títulos desbloqueables (`/tag`), los prefijos y sufijos personales, los contadores de títulos (`/tagcontador`) y los tags de rango animados (`tagfx.yml`) ahora son parte de **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)**, junto con el tabulador y los nametags. Kanban solo necesita Kaku y no necesita Chatalyst. Si usabas tags, títulos o efectos de rango animados, añade `Kanban-<versión>.jar` junto a Kaku. Después:

- **Ajustes:** viven en `plugins/Kanban/tags.yml`, `plugins/Kanban/tagfx.yml` y `Tag.Max_Length` en `plugins/Kanban/config.yml`, ya no en `plugins/Chatalyst/`. Recarga con `/kanban reload`, no con `/cht reload`.
- **El primer arranque trae tu trabajo, una sola vez.** Kanban copia `tags.yml`, `tagfx.yml`, la sección `Tag` de `players.yml` y los textos `tag.*` que cambiaste en `plugins/Chatalyst/lang/`, usando su propia marca de importación (así que en servidores donde Kanban ya corría también se importa una vez). De `plugins/Chatalyst/` no se borra nada.
- **Permisos y placeholders siguen funcionando.** Los permisos nuevos son `kanban.tag`, `kanban.tag.color`, `kanban.tag.others`, `kanban.tag.admin`, `kanban.admin.tags` y `kanban.tag.realname`, y los antiguos `chatalyst.tag*` y `chatalyst.admin.tags` siguen valiendo como alias. Kanban registra `%kanban_title_*%`, `%kanban_counter_*%`, `%kanban_achievement_*%`, `%kanban_collections_*%` y `%kanban_fx_*%`, y cuando Chatalyst está instalado, `{tag_prefix}`, `{tag_suffix}` y los placeholders antiguos `%chatalyst_*%` de títulos y efectos también siguen funcionando.
- **Lo guardado se queda donde estaba.** Los títulos desbloqueados, el título equipado, los tags personales, los contadores, los puntos y las recompensas pendientes viven en el almacenamiento común de Kaku. No se mueve nada.

Los detalles están en [Tags, títulos y efectos](https://kazuo404.github.io/Chatalyst-source/kanban/es/tags.html#si-vienes-de-chatalyst) y [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html#si-vienes-de-chatalyst).

### Los carteles flotantes y los carteles de colores ahora son de Kanban

Los carteles flotantes (`/cartel`, con su pixel art, murales de mapas y animaciones) y el texto de colores en carteles reales (`Fancy_Signs`) ahora son parte de **[Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)**, con lo demás que leen los jugadores. Kanban solo necesita Kaku y no necesita Chatalyst. Si los usabas, añade `Kanban-<versión>.jar` junto a Kaku. Después:

- **Ajustes:** `holograms.yml` y `signs.yml` viven en `plugins/Kanban/`. `Fancy_Signs` ya no está en `players.yml`. Recarga con `/kanban reload`, no con `/cht reload`.
- **El primer arranque trae tu trabajo, una sola vez.** Kanban copia tus carteles y murales (`data/holograms.yml`, `data/murals.yml`), la carpeta `images/`, los ajustes que difieran de los de fábrica y los textos que cambiaste, con su propia marca de importación. No se borra nada de `plugins/Chatalyst/`, y los carteles que ya estaban puestos en tus mundos se reconocen, no se duplican.
- **Los permisos siguen funcionando.** Los nuevos son `kanban.command.hologram`, `kanban.hologram.*` y `kanban.sign.*`; los antiguos `chatalyst.command.hologram`, `chatalyst.hologram.*` y `chatalyst.sign.*` siguen valiendo como alias. Los comandos de clic de los carteles ahora son `/kanban:cartel`.
- **Motivos de sanción:** los estilos con nombre (`<galaxy>Motivo`) en los motivos de expulsión, baneo y silencio ahora vienen de Kanban. Sin él esos motivos siguen aceptando colores y degradados.

Los detalles están en [Carteles y hologramas](https://kazuo404.github.io/Chatalyst-source/kanban/es/signs.html#si-vienes-de-chatalyst).

### La moderación del staff ahora es de Mamori

Chatalyst es ahora solo el chat. Todo lo que usa el staff para moderar a los jugadores es el plugin **[Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html)**: `/mute` y los puntos de advertencia, la suite de staff (`/staff`, `/ban`, `/kick`, `/freeze`, `/vanish`, revisión de inventarios, multicuentas, historial, cierre de emergencia), los reportes y tickets, la detección, los registros de contenedores y de combate y la seguridad del staff. Mamori solo necesita Kaku y no necesita Chatalyst. **Si actualizas Chatalyst sin añadir Mamori, el servidor se queda sin `/ban`, `/mute` ni `/staff`**: pon `Mamori-<versión>.jar` en `plugins/`, junto a Kaku. Después:

- **Ajustes:** están en `plugins/Mamori/`: `staff.yml` (`Mute`, `Warning_Points`, `Staff_Moderation`, `Staff_Activity`, `Staff_Security` y los avisos en vivo de los registros de contenedores y de combate), `detection.yml` y `reports.yml`. El `moderation.yml` de Chatalyst se queda solo con la moderación del chat (antispam, antibot, seguridad del chat, bloqueador de comandos, registro del chat, cooldowns de comandos). Se recarga con `/mamori reload`, no con `/cht reload`.
- **El primer arranque se trae tu trabajo, una sola vez,** en tres partes (detección, reportes, staff), cada una con su propia marca de importación: las secciones de arriba, los textos que cambiaste en `plugins/Chatalyst/lang/`, los registros antiguos de objetos del staff y las horas de servicio (`staff-activity.json`). No se borra nada de `plugins/Chatalyst/`.
- **Tus datos no se mueven.** Los baneos, muteos, avisos, historial, notas, multicuentas y reportes son los mismos registros en el almacenamiento de Kaku; Mamori los lee de ahí.
- **Los permisos siguen funcionando.** Los nombres nuevos son `mamori.*` (`mamori.command.ban`, `mamori.report.manage`, `mamori.staff.*`...); los antiguos `chatalyst.*` siguen valiendo como alias. Un plugin que pida por su cuenta un nombre antiguo (por ejemplo, una comprobación de permiso en la config de otro plugin) debería pedir el nodo `mamori.*`: los nombres antiguos nunca se dan por defecto, así que un operador sin ellos no cuenta.
- **Los comandos conservan su nombre.** La forma con prefijo es ahora `/mamori:ban` en vez de `/chatalyst:ban`. Un comando escrito como `chatalyst:tempban` en tus ajustes importados se renombra solo.
- **Lo que se queda en Chatalyst:** el filtro del chat y sus puntos de advertencia (llegan a Mamori cuando está instalado), `/clearchat`, `/chatlock`, `/slowmode`, `/chatlog`, los mensajes privados y `/spy`, el canal del staff (`/staffchat`) y la detección de la pregunta que abre una petición de soporte ("¿algún admin?"). `/support` en sí y los directorios del staff y de jugadores de una red son de Mamori.
- **Actualiza los dos a la vez.** Un Chatalyst antiguo que aún trae dentro la moderación del staff y el Mamori nuevo se pelearían por los mismos baneos, así que Mamori no arranca esas partes mientras vea uno (`/mamori status` lo dice).

Los detalles están en [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html#si-vienes-de-un-chatalyst-antiguo).

### Lo que te dice `/cht doctor` tras actualizar

No se borra nada solo, así que tras actualizar las copias viejas se quedan en `plugins/Chatalyst/` y Chatalyst las ignora. Editarlas ahí no cambia nada. `/cht doctor` te las muestra en una sola nota, por archivo y por el plugin del que es ahora cada parte (la tienda y Tebex también cuentan: `store.yml` y `Tebex` en `integrations.yml`, ambos de Ichiba):

```text
Left over from before the family split and ignored by Chatalyst (each plugin copied its part the first time it started): economy.yml: Market (Ichiba), Trade (Ichiba), Balance_Top (Ichiba) · integrations.yml: Rank_Catalog (Kaku) · whole files it no longer reads: gifts.yml, rentals.yml (Ichiba), chatgames.yml, events.yml, giveaway.yml (Matsuri). Change them in plugins/Ichiba/, plugins/Kaku/, plugins/Matsuri/ instead; these copies can go once you no longer need to go back to an older Chatalyst
```

Cubre dos clases de restos: **una sección que se mudó, dentro de un archivo que se queda** (como `Market` en `economy.yml` o `Rank_Catalog` en `integrations.yml`) y **un archivo entero que ya no se lee** (como `gifts.yml`). Una sección vacía del archivo de fábrica, como el `Rank_Catalog: {}` que traía Chatalyst 1.0.0, no aparece: no hay nada tuyo que mudar. Haz los cambios en los archivos nuevos.

Puedes borrar esas secciones y archivos cuando el otro plugin ya los haya importado. Mira [Problemas comunes](troubleshooting.md#cambie-market-o-rankcatalog-en-pluginschatalyst-y-no-pasa-nada).

### Las marcas de la importación

Ichiba, Matsuri, Kanban, Mado, Hashi y Mamori dejan en su carpeta unos archivos pequeños para recordar cómo fue una importación, y Kaku hace lo mismo con el catálogo de rangos. Nunca tienes que crearlos, editarlos ni borrarlos.

| Archivo | Qué significa |
|---|---|
| `.imported-from-chatalyst` | La importación terminó sin errores. No vuelve a hacerse. |
| `.chatalyst-import-pending` | La importación empezó pero alguna parte falló. El plugin reintenta lo que falta en el siguiente arranque. |
| `plugins/Matsuri/.imported-giveaways-from-chatalyst` | Matsuri importó los sorteos. Su pareja de pendiente es `.chatalyst-giveaways-import-pending`. |
| `plugins/Kanban/.imported-tags-from-chatalyst` | Kanban importó las etiquetas, los títulos y los efectos. Su pareja de pendiente es `.chatalyst-tags-import-pending`. |
| `plugins/Kanban/.imported-holograms-from-chatalyst` | Kanban importó los carteles. Su pareja de pendiente es `.chatalyst-holograms-import-pending`. |
| `plugins/Ichiba/.imported-market-from-chatalyst` | Ichiba importó la casa de subastas y el intercambio. Su pareja de pendiente es `.chatalyst-market-import-pending`. |
| `plugins/Ichiba/.imported-store-from-chatalyst` | Ichiba importó la tienda y Tebex. Su pareja de pendiente es `.chatalyst-store-import-pending`. |
| `plugins/Mamori/.imported-detection-from-chatalyst` | Mamori importó la detección, los registros de contenedores y de combate y la seguridad del staff. Su pareja de pendiente es `.chatalyst-detection-import-pending`. |
| `plugins/Mamori/.imported-reports-from-chatalyst` | Mamori importó los reportes y los marcadores de Dynmap. Su pareja de pendiente es `.chatalyst-reports-import-pending`. |
| `plugins/Mamori/.imported-staff-from-chatalyst` | Mamori importó los muteos, los puntos de advertencia, la suite de staff y las horas de servicio. Su pareja de pendiente es `.chatalyst-staff-import-pending`. |
| `plugins/Kaku/.imported-ranks-from-chatalyst` | Kaku importó el catálogo de rangos. Su pareja de pendiente es `.ranks-import-pending`: Kaku reintenta en el siguiente arranque o con `/kaku reload`. |

Cuando una parte falla, la consola dice qué archivo no se pudo leer, y el plugin arranca de momento con su copia de fábrica de ese archivo. Arregla el archivo en `plugins/Chatalyst/` (casi siempre un error de YAML) y reinicia: el siguiente arranque lo trae. Una copia de fábrica que hayas editado mientras tanto se respeta y no se reemplaza.

### moved-out.yml

En un servidor actualizado desde una versión muy antigua, en la que todos los ajustes estaban en un único `config.yml` grande, Chatalyst reparte ese archivo en sus archivos por tema en el primer arranque. Las secciones que ahora son de otro plugin de la familia (`Balance_Top`, `Gifts`, `Gift_Tiers`, `Rentals`, `Rental_Categories`, `Rental_Offers`, `Market`, `Trade`, `Store`, `Store_Catalog`, `Store_Sections`, `Tebex`, `Chat_Games`, `Chat_Game_Questions`, `Giveaway`, `Giveaway_Categories`, `Giveaway_Menu`, `Giveaway_Prizes`, `Panel`, `Nametag`, `Tab_List`, `TAB`, `Tag`, `Holograms`, `Hologram_Presets`, `Fancy_Signs`, `Discord`, `Rank_Catalog`, `Mute`, `Warning_Points`, `Staff_Moderation`, `Staff_Security`, `Staff_Item_Audit`, `Item_Watch`, `Autoclick`, `Xray`, `Anti_Exploit`, `Reports`, `Dynmap` y `Staff_Activity`) no van a los archivos de Chatalyst. Se guardan en `plugins/Chatalyst/moved-out.yml`, para que el plugin que las tiene las importe, arranque primero el que arranque. Las secciones `Database` y `Staff_Activity` son la excepción: se quedan en `config.yml`, donde las buscan Kaku y Mamori.

Chatalyst nunca lee `moved-out.yml`. Cuando los plugins dueños de esas secciones ya las han importado (sus carpetas tienen sus marcas de importación), puedes borrarlo. El archivo solo aparece en ese caso tan antiguo; la mayoría de los servidores nunca lo ven.

Si un servidor se repartió antes de que existiera `moved-out.yml`, esas secciones pueden seguir en el `config.yml` de Chatalyst. `/cht doctor` las señala: Chatalyst las ignora, el plugin dueño de cada una la importa de allí, y puedes borrarlas de `config.yml` cuando ya se hayan importado.

## Entérate de las versiones nuevas

Chatalyst puede buscar una versión nueva al arrancar y avisar a los admins cuando entran. Nunca descarga nada por su cuenta. Los ajustes están en `config.yml`:

```yaml
Updates:
  Check: true
  Url: ""
  Notify_Admins: true
  # Opcional: enlace en el que los admins pueden hacer clic en el aviso (la página del recurso).
  Download_Url: ""
```

`Check` enciende o apaga la comprobación: ponlo en `false` para apagarla. Con `Url` vacío, las copias de BuiltByBit preguntan a BuiltByBit por la última versión. Rellena `Url` solo si quieres usar tu propia dirección.

## Si algo va mal después de actualizar

1. Ejecuta `/cht doctor`. Lista los ajustes desconocidos o incorrectos con la línea exacta.
2. Si un YAML está roto, Chatalyst sigue funcionando: guarda una copia del `config.yml` roto como `config-broken-<fecha>.yml`, conserva tu clave de licencia y arranca con un archivo limpio. Pasa tus cambios desde la copia guardada.
3. ¿Sigues atascado? Mira [Problemas comunes](troubleshooting.md) o pregunta en Discord.