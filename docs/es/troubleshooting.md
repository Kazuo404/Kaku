# Problemas comunes

Los problemas que más se encuentran los dueños de servidores, por qué pasan y cómo arreglar cada uno.

¿Algo no funciona como esperabas? Busca el síntoma aquí abajo. Cada apartado dice por qué pasa y qué cambiar. Si el tuyo no está, ejecuta primero `/cht doctor`: revisa tu configuración y enseña la línea exacta de cualquier error.

## Chatalyst no arranca y la consola nombra a Kaku

Chatalyst corre sobre Kaku, el core gratuito. Cuando falta Kaku, el servidor carga Chatalyst igualmente, y es el propio Chatalyst quien escribe este aviso en la consola y se desactiva (el aviso sale en inglés):

```text
==============================================================
 Chatalyst did not start.
 Kaku is not installed.

 Chatalyst needs Kaku, the free core the whole family runs on.
 Download the latest Kaku jar (Kaku-<version>.jar): https://kazuo404.github.io/Chatalyst-source/en/install.html
 Put it in your plugins folder, next to Chatalyst, and restart the server.
==============================================================
```

Descarga `Kaku-<versión>.jar` de la [última versión publicada](https://github.com/Kazuo404/Kaku/releases/latest), ponlo en `plugins/` junto a Chatalyst y reinicia.

- Si la segunda línea dice `Kaku is installed but did not start: see its own lines above.`, Kaku está pero ha fallado: lee las líneas del propio Kaku más arriba en la consola (mira [Kaku no arranca](#kaku-no-arranca)).
- Si la segunda línea dice `The installed Kaku is from an older download than this plugin.`, o las líneas del propio Kaku dicen que un plugin `is from an older download than this Kaku and will not start with it`, actualiza el jar que nombre: todos los jars de la familia se actualizan a la vez.
- [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html), [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html), [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html), [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html), [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html), [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) y [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/es/kazari.html) escriben el mismo aviso con su nombre cuando se instalan sin Kaku.
- Mientras un plugin de la familia está apagado por esto, ninguno de sus comandos queda registrado: al escribirlos responden como un comando desconocido. Vuelven en cuanto instalas Kaku y reinicias el servidor.

## Kaku no arranca

Kaku es el dueño del [almacenamiento](storage.md) que usa toda la familia. Si no puede abrirlo, escribe este bloque en la consola (en inglés) y se desactiva, y **tampoco arranca ningún otro plugin de la familia** (Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi, Kazari):

```text
Kaku did NOT start.
Kaku could not open its storage (MYSQL, data folder ...): ...
```

La línea siguiente da el motivo. La contraseña de la base de datos nunca se muestra. Los demás plugins dicen entonces `Kaku is installed but did not start: see its own lines above.` y no escriben nada. No se cambia nada de tus datos mientras Kaku se niega a arrancar. Las causas habituales:

- **MySQL está caído, o los valores de conexión están mal.** Comprueba que la base de datos funciona y que `Host`, `Port`, `User` y `Password` son correctos en `plugins/Kaku/config.yml`, y reinicia.
- **`plugins/Kaku/config.yml` tiene un error de YAML.** El mensaje nombra el problema. Corrige la línea y reinicia.
- **Borraste `plugins/Kaku/config.yml` y tu copia antigua de Chatalyst dice MySQL o SQLite.** Kaku no arranca sobre archivos YAML vacíos, porque escondería tus datos reales. Restaura `plugins/Kaku/config.yml` desde tu copia de seguridad, o borra `plugins/Kaku/.imported-from-chatalyst` y reinicia para importar otra vez la copia de Chatalyst.
- **Instalaste Kaku pero sigues con Chatalyst 1.0.0.** El mensaje empieza por `Chatalyst 1.0.0 is installed, and it is the all-in-one version from before Kaku`. Ese Chatalyst guarda sus datos por su cuenta, y Kaku no abre los mismos datos a la vez. Chatalyst 1.0.0 sigue funcionando solo. Para usar Kaku y los plugins que lo necesitan, actualiza Chatalyst a la versión que funciona sobre Kaku: se trae tu configuración y tus datos por sí sola.
- **`plugins/Chatalyst/config.yml` no se puede leer en la primera importación tras actualizar.** El mensaje termina con `Repair that file, or create plugins/Kaku/config.yml yourself with the right Database section, and restart.` Haz justo eso. Kaku deja `plugins/Kaku/.chatalyst-import-pending` e importa cuando reinicias con el archivo arreglado.

Mira [Almacenamiento y base de datos](storage.md#cuando-kaku-no-arranca) y [Actualizar](upgrading.md#actualizar-desde-chatalyst-100-el-almacenamiento-pasa-a-kaku).

## `/kaku` dice que un plugin "no arrancó"

Kaku funciona, pero un plugin de la familia se apagó solo. Ejecuta `/kaku` para ver cuál y después:

1. Lee la consola **desde el principio** del registro. El plugin escribió el motivo al arrancar (un archivo de configuración con un error, una librería que falta, una base de datos a la que no llegó).
2. Ejecuta `/kaku doctor <plugin>` para ver qué está mal en sus archivos.
3. Arréglalo y reinicia el servidor.

Mientras está apagado, sus comandos no existen. Si es Ichiba, tus compras de Tebex se guardan entretanto y se entregan cuando arranque: mira [Gestionar la familia](family.md#tus-compras-de-tebex-no-se-pierden). Si ves `The purchase could NOT be saved`, entrega esa compra al jugador a mano.

## Un módulo no arrancó pero el plugin sí

En Ichiba y Matsuri, un módulo que falla al arrancar se apaga solo y los demás siguen. La consola dice `Module '<nombre>' failed to start and was switched off (<motivo>)`, `/kaku status` lo lista bajo el plugin como `! <módulo> did not start: <motivo>`, y sus comandos desaparecen de `/kaku help`. Arregla el motivo (normalmente su archivo) y reinicia: un módulo que falló se intenta de nuevo en el siguiente arranque. Mira los [módulos aislados](family.md#módulos-aislados).

## No sé qué está mal

Ejecuta `/kaku doctor`. Pide a Kaku y a cada plugin de la familia que se revisen y escribe una sección por cada uno (`/cht doctor` es lo mismo). `/kaku doctor <plugin>` revisa solo uno. Una línea `Alguna comprobación no pudo ejecutarse: <motivo>` significa que ese plugin no pudo terminar sus comprobaciones, así que no la leas como "todo bien". Mira [Gestionar la familia](family.md#kaku-doctor).

## El chat se ve como el de vanilla o como el de otro plugin

Otro plugin de chat está formateando el chat después de Chatalyst, o el formato de Chatalyst está apagado.

1. Comprueba `Chat.Enabled: true` en `chat.yml`.
2. Usa un solo plugin que formatee el chat. Si mantienes EssentialsX Chat o uno parecido, quítalo o apaga su formato.

Los detalles están en [Compatibilidad y conflictos](compatibility.md#otros-plugins-de-chat).

## /msg dice que los mensajes privados están desactivados

El interruptor del dueño está apagado. Vuelve a encenderlo en `players.yml` y recarga:

```yaml
Private_Messages:
  Enabled: true
```

El correo (`/inbox`) es otro sistema y tiene su propio interruptor.

## /msg no encuentra a un jugador de otro servidor

Los privados solo cruzan servidores con `Proxy.Enabled: true` en `network.yml`, una [red](network.md) que funcione y esta versión en todos los servidores. Un jugador en vanish también contesta como no conectado.

## Falta el canal de party o el de región

Un canal que no puede funcionar no se carga. `party` necesita el plugin Parties (o el que indique su campo `Party:`) y `region` necesita WorldGuard o una región de chat creada con `/cht region add`. La consola dice por qué. Mira [Canales](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/channels.html).

## Al pulsar un nombre se sugiere /inbox en vez de /msg

Con el [correo](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/mail.html) activado, el clic sigue `Chat.Name_Click_Prefer` en `chat.yml`. Ponlo en `msg` y ejecuta `/cht reload`.

## Los colores no son los de esta wiki

Actualizar conserva tus archivos, así que un servidor instalado antes de la 1.0.1 mantiene sus colores antiguos. Mira [Actualizar](upgrading.md#actualizar-a-la-101).

## Los rangos salen sin prefijo o sin color

- El formato de fábrica usa `%luckperms_prefix%`, que necesita PlaceholderAPI con la expansión de LuckPerms. Sin PlaceholderAPI, cámbialo por `{player_prefix}` en `formats/chat.yml`.
- `{rank_color}` toma el primer color del prefijo. Ponle color a tu prefijo de LuckPerms, por ejemplo `&c[OWNER]`. Valen tanto los códigos `&` como MiniMessage.

## Un comando responde con el mensaje de otro plugin

Dos plugins registraron el mismo comando y ganó el otro. Al arrancar, Chatalyst avisa de los comandos que "responde otro plugin". Decide qué plugin debe quedarse con cada comando:

- Para dejárselo al otro plugin y quitar el aviso, añade el nombre a `Commands_Owned_Elsewhere` en `config.yml`.
- Para que responda Chatalyst, quita o desactiva el comando en el otro plugin. La versión de Chatalyst siempre está disponible como `/chatalyst:<comando>`.

Mira [Compatibilidad y conflictos](compatibility.md#conflictos-de-comandos).

## La [x] de borrar mensajes no hace nada

Borrar funciona con las líneas que Paper entregó como chat firmado. Una línea que llegó sin firma válida, o como mensaje de sistema (por ejemplo la que envía otro plugin), no se puede quitar de la pantalla de los jugadores. Los muteos y el antispam siguen funcionando; `/clearchat` es la alternativa.

## Los jugadores ven todos los comandos al escribir /

Desde Minecraft 1.13 el juego construye esa lista en el lado del jugador, así que ningún plugin puede exigir un mínimo de letras. Chatalyst ya oculta los comandos para los que el jugador no tiene permiso y los que dan información de plugins, con el filtro del tabulador (`Tab_Complete` en `chat.yml`).

## No sale ningún nombre encima de la cabeza

El nombre de vanilla está oculto (por TAB o por el nametag flotante), pero el nametag flotante no está funcionando. Los nametags los pinta [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html): comprueba que esté instalado y que `Nametag.Fancy.Enabled: true` en `plugins/Kanban/nametag.yml`. Es un ajuste distinto del `Nametag.Enabled` clásico. Mira [Tab y nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html).

## Los mensajes de Discord no llegan al juego

El bot es el plugin [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html), así que comprueba que esté instalado y revisa sus ajustes en `plugins/Hashi/config.yml` (no en el `integrations.yml` de Chatalyst): `Discord.Enabled: true`, el token del bot, los ids del servidor y del canal, y que **Message Content Intent** esté activado en el portal de desarrolladores de Discord. Después ejecuta `/hashi reload` y `/hashi doctor`. Mira [Bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html).

## La configuración se rompió pero el servidor arrancó

Es a propósito. Cuando un YAML no se puede leer, Chatalyst guarda una copia como `config-broken-<fecha>.yml`, conserva tu clave de licencia, arranca con un archivo limpio y enseña la línea exacta del error. Arregla la copia, pasa tus cambios y ejecuta `/cht doctor`.

## Una función no hace nada

La mayoría de extras vienen apagados. Ejecuta `/cht features`: lista lo que está apagado y el ajuste exacto que hay que cambiar. Mira [Activar extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/features.html).

## El panel web no abre

El panel es el plugin [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html), así que revisa esto por orden:

1. **¿Está instalado Mado?** `/chatalyst panel` responde que el servidor no tiene panel web cuando no lo está. Pon `Mado-<versión>.jar` en `plugins/` junto a Kaku y reinicia.
2. **¿Está encendido?** `Panel.Enabled` viene en `false`. Ponlo en `true` en `plugins/Mado/config.yml` (no en el `config.yml` de Chatalyst) y ejecuta `/mado reload`. El banner de Mado muestra `Panel: listening on ...` cuando está en marcha.
3. **¿Está libre el puerto?** Si otro programa lo usa, la consola dice `[Panel] Could not start on 127.0.0.1:8765 (...). Is the port in use? The panel stays off.` Cambia `Panel.Port` y ejecuta `/mado reload`.
4. **¿Abres la dirección correcta?** Con `Bind: "127.0.0.1"` el panel solo responde en la propia máquina del servidor. Mira [Abrirlo a tu staff](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html#abrirlo-a-tu-staff).
5. **¿Arrancó Kaku?** Si la consola nombra a Kaku, Mado se desactivó: mira [el primer problema de esta página](#chatalyst-no-arranca-y-la-consola-nombra-a-kaku).

Si actualizaste desde un Chatalyst antiguo y los ajustes del panel no vinieron, busca en la consola `Imported what you had set up for the web panel` y las marcas en `plugins/Mado/`: mira [Actualizar](upgrading.md#el-panel-web-ahora-es-de-mado).

## Cambié Market (o Rank_Catalog) en plugins/Chatalyst y no pasa nada

Esas secciones se mudaron a otros plugins de la familia, y lo que queda en `plugins/Chatalyst/` tras actualizar es una copia vieja que Chatalyst ya no lee. No se borra nada solo, así que sigue ahí, pero editarla no cambia nada.

| Editaste, en `plugins/Chatalyst/` | Ahora se edita en | Recarga con |
|---|---|---|
| `Market` o `Trade` en `economy.yml` | `plugins/Ichiba/market.yml` | `/ichiba reload` |
| `Rank_Catalog` en `integrations.yml` | `plugins/Kaku/ranks.yml` | `/kaku reload` |
| `store.yml`, o `Tebex` en `integrations.yml` | `plugins/Ichiba/store.yml`, `plugins/Ichiba/tebex.yml` | `/ichiba reload` |
| `gifts.yml`, `rentals.yml`, `Balance_Top` | `plugins/Ichiba/` | `/ichiba reload` |
| `chatgames.yml`, `events.yml`, `giveaway.yml` | `plugins/Matsuri/` | `/matsuri reload` |
| `nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` en `players.yml` | `plugins/Kanban/` (`nametag.yml`, `tags.yml`, `tagfx.yml`, `Tag` en `config.yml`) | `/kanban reload` |
| `Panel` en `config.yml`, `panel-audit.log` | `plugins/Mado/config.yml`, `plugins/Mado/panel-audit.log` | `/mado reload` |
| `Discord` en `integrations.yml` | `Discord` en `plugins/Hashi/config.yml` | `/hashi reload` |

`/cht doctor` te dice qué copias viejas siguen ahí, en una sola nota que empieza por `Left over from before the family split...` y nombra cada archivo y el plugin del que es ahora. Haz tu cambio en el archivo nuevo y recárgalo. Si el plugin todavía no está instalado (por ejemplo `/ah` no existe), añade su jar junto a Kaku: mira [Actualizar](upgrading.md#funciones-que-pasan-a-otro-plugin-de-la-familia). `Trade_Plugins` es lo único de `economy.yml` que se queda en Chatalyst.

## Tebex dice que ejecutó el comando pero no llegó nada

Tebex da un comando por hecho en cuanto lo envía y nunca lo reenvía, así que mira la **consola** a la hora de la compra. Chatalyst e Ichiba nunca dejan caer una entrega en silencio:

| La consola dice | Qué significa | Qué hacer |
|---|---|---|
| `No store is running, so a purchase arrived with nowhere to go and was SAVED (not delivered): ...` (o `The store is not running, so ...` si Chatalyst no está instalado) | La entrega llegó al servidor pero no había tienda en marcha (Ichiba no está instalado, o su tienda no arrancó). Está **guardada**, no perdida. | Instala `Ichiba-<versión>.jar` junto a Kaku, o arregla lo que la paró, y reinicia. Al arrancar la consola dice `Shop bridge queue: N of M parked purchase(s) handled at startup.` y el comprador la recibe. |
| `... paid purchase(s) are still parked and NOT delivered` (SEVERE) | La tienda está en marcha pero `Store.Enabled` (productos) o `Tebex.Enabled` (rangos) están en `false`, así que la compra espera. | Actívalo en `plugins/Ichiba/store.yml` o `tebex.yml`, y ejecuta `/ichiba reload` o reinicia. |
| `... AND the purchase could NOT be saved ... It was NOT recorded: deliver it by hand.` | No había tienda **y** la compra ni siquiera se pudo guardar (falló el almacenamiento). La consola imprime el comando entero. | Ejecuta ese comando a mano (`ichiba store give ...` o `ichiba tebex grant ...`) cuando la tienda funcione, y mira [Kaku no arranca](#kaku-no-arranca). |
| Nada sobre la compra | Tebex no ejecutó el comando. | Revisa los comandos del paquete en el panel de Tebex y que el plugin oficial de Tebex esté conectado a tu tienda. |

Si la tienda está en marcha y la consola no muestra ninguna línea, ejecuta `ichiba store status` o `ichiba tebex status` y comprueba que el id del producto (`Store_Catalog`) o del rango (`Rank_Catalog` en `plugins/Kaku/ranks.yml`) del comando de Tebex existe, escrito igual. Los comandos `chatalyst store give ...` y `chatalyst tebex grant ...` siguen funcionando y se guardan del mismo modo. Mira [Tienda, rangos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html#una-compra-que-llega-sin-tienda-en-marcha).

## Sigo atascado

Pregunta en Discord (https://discord.gg/uWTNeBmMT3). Incluye el software y la versión del servidor, la versión de Chatalyst y el log completo del arranque.