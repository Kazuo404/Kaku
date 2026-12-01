# Gestionar la familia

Mira qué plugins de la familia están en marcha, lee sus comandos en un solo sitio, diagnostícalos, recárgalos en el orden correcto y sabe qué pasa cuando uno no arranca.

Chatalyst es un plugin de una familia de nueve: Kaku (el núcleo gratuito), Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi y Kazari. No hace falta aprender nueve juegos de comandos para cuidarlos. **Kaku es la recepción**: un solo comando, `/kaku`, te dice qué hay instalado y si está sano, lista los comandos de cada plugin, los diagnostica y los recarga por ti.

Esta página trata la familia en conjunto. Cada plugin tiene su propia página: [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html), [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html), [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html), [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html), [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html), [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) y [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/es/kazari.html).

## Qué es la familia

| Plugin | Qué lleva | Carpeta |
|---|---|---|
| Kaku | El núcleo gratuito: el [almacenamiento](storage.md) común, el catálogo de rangos, los textos de la familia y esta recepción. | `plugins/Kaku/` |
| Chatalyst | El chat: formatos, canales, el filtro del chat, mensajes privados, correo y apodos. | `plugins/Chatalyst/` |
| [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) | La moderación del staff: [muteos, baneos y avisos](https://kazuo404.github.io/Chatalyst-source/mamori/es/punishments.html), la [suite de staff](https://kazuo404.github.io/Chatalyst-source/mamori/es/staff-suite.html) (`/staff`), los [reportes](https://kazuo404.github.io/Chatalyst-source/mamori/es/reports.html) y la detección. | `plugins/Mamori/` |
| [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html) | Casa de subastas, intercambio, ranking de dinero, cajas de regalo, alquileres, la tienda de objetos y Tebex. | `plugins/Ichiba/` |
| [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html) | El concurso del chat, los [sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html), los eventos programados y los minijuegos en directo. | `plugins/Matsuri/` |
| [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) | Todo lo que ve el jugador: tabulador, [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html), [tags y títulos](https://kazuo404.github.io/Chatalyst-source/kanban/es/tags.html), scoreboard, MOTD, bossbar, actionbar y [carteles flotantes](https://kazuo404.github.io/Chatalyst-source/kanban/es/signs.html). | `plugins/Kanban/` |
| [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html) | El [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html). | `plugins/Mado/` |
| [Hashi](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) | El [bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html): puente de chat, vinculación de cuentas y rangos en Discord. | `plugins/Hashi/` |
| [Kazari](https://kazuo404.github.io/Chatalyst-source/kazari/es/kazari.html) | Cosméticos de partículas gratuitos: auras y estelas. | `plugins/Kazari/` |

Son jars separados y cada uno solo pide Kaku. Instala los que quieras. Cuando el servidor termina de cargar, Kaku escribe una línea en la consola con los plugins que están en marcha:

```text
Family: Chatalyst 2.0.0, Ichiba 2.0.0, Mado 2.0.0. Run /kaku.
```

## El comando `/kaku`

| Comando | Qué hace |
|---|---|
| `/kaku` o `/kaku status` | Lista cada plugin de la familia con su versión y su estado. |
| `/kaku doctor [plugin]` | Diagnostica Kaku y cada plugin, o solo el que nombres. |
| `/kaku help [plugin] [página]` | Los comandos de toda la familia en una sola lista. |
| `/kaku reload [all \| plugin]` | Recarga Kaku (sin palabra), un plugin o toda la familia. |
| `/kaku storage [status \| import]` | El [almacenamiento](storage.md) común y la importación de YAML. |

Los nombres de plugin son `kaku`, `chatalyst`, `mamori`, `ichiba`, `matsuri`, `kanban`, `mado`, `hashi` y `kazari`, y el autocompletado ofrece los que tengas. Si escribes uno que no está instalado, Kaku responde `No hay ninguna pieza llamada foo. Disponibles: ...` con la lista real. Todo funciona también desde la consola.

### Permisos

| Permiso | Por defecto | Qué permite |
|---|---|---|
| `kaku.admin` | op | Todo `/kaku`. Incluye `kaku.help`. |
| `kaku.help` | op | Solo `/kaku help`. Los jugadores no lo reciben por defecto; puedes dárselo, por ejemplo, a tus ayudantes. |

Quien solo tiene `kaku.help` y escribe `/kaku` ve la ayuda. Cualquier otro subcomando responde `No tienes permiso.`

### `/kaku status`

```text
✦ Kaku 2.0.0 · API 4 · 6 pieza(s) de la familia
 - Chatalyst 2.0.0 · en marcha
 Funciones: 11 encendidas · 27 apagadas · /cht features las lista
 - Matsuri 2.0.0 · en marcha
 Módulos encendidos: 1 · events
 - chatgames apagado · chatgames.yml · Chat_Games.Enabled: true lo enciende
 - giveaway apagado · giveaway.yml · Giveaway.Enabled: true lo enciende
 - live-events apagado · live-events.yml · Live_Events.Enabled: true lo enciende
 - Ichiba 2.0.0 · en marcha
 Módulos encendidos: 1 · market
 - rental apagado · rentals.yml · Rentals.Enabled: true lo enciende
 - gifts apagado · gifts.yml · Gifts.Enabled: true lo enciende
 - baltop apagado · config.yml · Balance_Top.Enabled: true lo enciende
 - store apagado · store.yml · Store.Enabled: true lo enciende
 - Mado 2.0.0 · en marcha
 Panel web: escuchando en 127.0.0.1:8799
 - Kanban 2.0.0 · en marcha
 Kanban: tab, nametags fancy, títulos (12)
 - Hashi 2.0.0 · en marcha
 Bot de Discord: apagado (Discord.Enabled: false)
 Cuentas vinculadas: 0 · sincronizar rangos: no · vínculo obligatorio: no
 Chatalyst: instalado · sin él el bot no tiene canales de chat, sanciones ni reportes
 Almacenamiento: YAML · plugins/Chatalyst/data · servidor lobby
```

Las líneas exactas dependen de lo que tengas instalado y del idioma del servidor. Un plugin puede añadir un bloque corto bajo su línea: Chatalyst dice cuántas funciones están encendidas y apagadas, Mamori lista qué partes suyas están en marcha, apagadas o no pudieron arrancar, Ichiba y Matsuri listan los módulos encendidos y, de cada uno apagado, el archivo y el ajuste que lo encienden (de fábrica casi todo viene apagado), Kanban dice qué está pintando, Hashi dice si el bot está conectado y Mado dice si el panel web escucha, está apagado o está encendido pero sin escuchar.

### Los estados

| Estado | Qué significa | Qué hacer |
|---|---|---|
| `en marcha` | El plugin arrancó y no avisa de ningún problema. | Nada. |
| `en marcha, con errores` | Arrancó, pero algo dentro está roto. La línea de debajo dice qué. | Ejecuta `/kaku doctor <plugin>` y lee la consola. |
| `en marcha, pero no informa a /kaku` | Es un plugin de la familia, pero de una versión que no se apunta a la recepción. Funciona, pero `/kaku` no puede decir más. | Actualízalo a la misma versión que Kaku. |
| `no arrancó` | El plugin está instalado pero se apagó solo. | Lee la consola desde el principio: dice por qué. Mira [cuando un plugin no arranca](#cuando-un-plugin-no-arranca). |

### `/kaku doctor`

El doctor pide a cada plugin que se revise y escribe una sección por cada uno:

```text
✦ Doctor de la familia
» Kaku
   ✓ Nada que avisar.
» Chatalyst
   ! <lo que encontró>
» Ichiba
   ✓ Nada que avisar.
```

`/kaku doctor ichiba` revisa solo ese plugin. Si un plugin no puede hacer alguna de sus comprobaciones, lees `Alguna comprobación no pudo ejecutarse: <motivo>` en lugar de un falso "nada que avisar". `/chatalyst doctor` es el mismo doctor. Para probar la conexión con Discord usa `/hashi doctor`; `/chatalyst doctor discord` es solo un atajo y te avisa si Hashi no está instalado.

### `/kaku help`

`/kaku help` lista los comandos de cada plugin, agrupados por plugin, y solo los que **tú** puedes usar. Un comando que no puede funcionar en este servidor también se oculta: `/baltop` sin Vault, o los comandos de un módulo que no arrancó. Al hacer clic en un comando, se escribe en tu chat. Cuando hay muchos, la lista tiene páginas:

```text
/kaku help
/kaku help 2
/kaku help ichiba
/kaku help ichiba 2
```

`/chatalyst help` y `/cht help` muestran esta misma lista. Ya no es una lista solo de Chatalyst.

### Recargar

| Comando | Qué recarga |
|---|---|
| `/kaku reload` | Solo Kaku: su `config.yml` (los ajustes del almacenamiento) y `ranks.yml`. |
| `/kaku reload <plugin>` | Un plugin: `chatalyst`, `mamori`, `ichiba`, `matsuri`, `kanban`, `mado`, `hashi` o `kazari`. |
| `/kaku reload all` | Toda la familia, un plugin tras otro. |
| `/chatalyst reload` | Solo Chatalyst. Termina avisándote de que `/kaku reload all` lo recarga todo. |
| El botón "Reload configuration" del [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) | Toda la familia, igual que `/kaku reload all`. |

`/kaku reload all` va plugin por plugin y **Mado es siempre el último**, porque al recargarlo puede reiniciarse el servidor web que lleva la petición. Recibes una línea por plugin:

```text
 ✓ Kaku · recargado en 12 ms
 ✓ Chatalyst · recargado en 140 ms
 ✓ Ichiba · recargado en 31 ms
 ✗ Matsuri · falló tras 9 ms: <motivo>
 - Mado · no está en marcha
```

- `recargado en ... ms` salió bien.
- `falló tras ... ms: <motivo>` no salió. Los demás plugins se recargan igualmente.
- `no tiene nada que recargar desde aquí` y `no está en marcha` no son errores.

Solo corre una recarga a la vez. Si pides otra demasiado pronto, Kaku dice `Ya hay otra recarga en marcha; prueba de nuevo en un momento.`

> [!NOTE]
> Si cambiaste `Panel.Port`, `Panel.Bind` o `Panel.Enabled` en Mado, la respuesta llega primero y el panel se mueve un segundo después: vuelve a entrar.

## Cuando un plugin no arranca

Un plugin de la familia puede fallar al arrancar (un archivo de configuración con un error, una librería que falta, un fallo). El servidor sigue en marcha y Kaku también, así que puedes ver qué pasó:

1. **Consola.** El plugin escribe el motivo al arrancar. Lee el registro desde el principio, no desde el final.
2. **`/kaku status`** muestra `no arrancó` junto a él.
3. **`/kaku doctor <plugin>`** lista lo que está mal en sus archivos.
4. Arregla la causa y reinicia el servidor.

Si es Kaku quien no puede arrancar, no arranca ningún plugin de la familia. Mira [cuando Kaku no arranca](storage.md#cuando-kaku-no-arranca).

Los comandos de un plugin que no arrancó no existen. Si alguien escribe uno que Kaku conoce, lee `<plugin> no arrancó, así que <comando> no se atendió. Mira la consola desde el principio para ver por qué.`

### Tus compras de Tebex no se pierden

Tebex entrega una compra ejecutando un comando en la consola, como `ichiba tebex ...`. Si Ichiba está instalado pero no arrancó, nadie respondería a ese comando y una compra pagada se perdería. Kaku lo evita:

- Cuando el servidor termina de cargar, Kaku responde a las palabras `ichiba` y `chatalyst`, **solo del plugin que no arrancó** y solo si ningún otro plugin se ha quedado la palabra. La consola lo dice con cada palabra:

  ```text
  /ichiba is not answered because Ichiba did not start: Kaku answers it so a purchase sent to it is saved instead of lost.
  ```

- Una entrega de compra que llega a la consola (`ichiba tebex ...`, `ichiba store give ...` o lo mismo con `chatalyst`) se **guarda en la cola** del almacenamiento común. La consola lo muestra en rojo y el staff conectado recibe el mismo aviso:

  ```text
  The store is not running, so a purchase arrived with nowhere to go and was SAVED (not delivered): /ichiba tebex grant ... . It will be delivered when the store starts.
  ```

- Cuando Ichiba arranca, entrega lo que esperaba, **una sola vez**. La misma compra que llega dos veces se guarda una.
- Las consultas, como `ichiba store status`, y lo que escriba un jugador no se guardan. Solo reciben esa respuesta de que no arrancó.
- Si la compra ni siquiera pudo guardarse, la consola dice `The store is not running AND the purchase could NOT be saved ... It was NOT recorded: deliver it by hand.` Entrega esa compra al jugador a mano.

Lo que haces tú: arregla el motivo por el que Ichiba no arrancó y reinicia. Las compras guardadas se entregan solas. Kaku suelta la palabra en cuanto arranca el plugin al que pertenece.

## Módulos aislados

Ichiba y Matsuri se componen de módulos (el mercado, la tienda, Tebex, el concurso, los eventos...). Cada uno arranca por su cuenta. Si uno falla al arrancar, **solo ese módulo se apaga** y los demás siguen. Un mercado roto no detiene la tienda, ni Tebex, ni el respaldo de `/chatalyst` por donde llegan las compras.

Cuando ocurre:

- La consola muestra `Module '<nombre>' failed to start and was switched off (<motivo>). The modules that started keep running.`
- `/kaku status` lo lista bajo su plugin, como `! <módulo> did not start: <motivo>`.
- `/kaku doctor <plugin>` también lo cuenta.
- Los comandos de ese módulo desaparecen de `/kaku help`.

Arregla el motivo (normalmente un archivo) y reinicia el servidor: un módulo que falló se intenta de nuevo en el siguiente arranque, no al recargar.

## Qué ve cada persona

El autocompletado de `/chatalyst` enseña a cada uno solo lo que puede usar: un jugador ve los comandos de jugador, un moderador los de moderación y un admin todo. `/kaku help` sigue la misma regla.

## Después de instalar

Nada más instalar un plugin de la familia, ejecuta `/kaku`. Cada plugin que hayas puesto en `plugins/` debería decir `en marcha`. Después ejecuta `/kaku doctor` y lee lo que cuenta.