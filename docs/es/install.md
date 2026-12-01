# Instalación en 5 minutos

Pon Kaku, el core gratuito, y los plugins de la familia que quieras en tu servidor, añade la licencia de los de pago y comprueba que todo ha arrancado.

> [!NOTE]
> Todos los plugins de la familia corren sobre **Kaku**, el core gratuito: instálalo primero. Descarga `Kaku-<versión>.jar` de la [última versión publicada](https://github.com/Kazuo404/Kaku/releases/latest) y ponlo en `plugins/`. No cuesta nada, no tiene licencia y se instala una sola vez: todos los plugins de la familia corren sobre el mismo Kaku.

Esta página instala la familia: primero Kaku y después los plugins que quieras. Usa como ejemplo Chatalyst, el plugin de chat; cualquier otro plugin se añade igual. Solo necesitas acceso a los archivos del servidor y a la consola.

## Antes de empezar

| Necesitas | Por qué |
|---|---|
| Kaku, el core gratuito | Todos los plugins de la familia corren sobre él y ninguno arranca sin él. Descárgalo de la [última versión publicada](https://github.com/Kazuo404/Kaku/releases/latest). |
| Un servidor Paper, Purpur o Folia, Minecraft 1.21.1 a 26.3 | La familia usa funciones de Paper. En Spigot no carga. |
| Java 21 (Minecraft 1.21.1 a 1.21.11) o Java 25 (26.1 y posteriores) | La misma Java que ya necesita tu servidor. |
| Internet en el primer arranque | Paper descarga unas librerías, y cada plugin de pago (Chatalyst, Ichiba, Matsuri y Mamori) comprueba su compra con BuiltByBit al arrancar. Mira [Licencia y activación](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html). |

## Paso 1: añade los jars

1. Para el servidor. Copiar un jar con el servidor encendido puede dejarlo a medio escribir.
2. Descarga `Kaku-<versión>.jar` de la [última versión publicada](https://github.com/Kazuo404/Kaku/releases/latest) y ponlo en la carpeta `plugins/`. Si ya lo tienes por otro plugin de la familia, sáltate este paso.
3. Pon los jars de los plugins que quieras en la misma carpeta `plugins/`, por ejemplo `Chatalyst-<versión>.jar`. La lista completa está en [Otros plugins de la familia](#otros-plugins-de-la-familia).
4. Arranca el servidor una vez. Cada plugin crea su propia carpeta con todos sus archivos: `plugins/Kaku/`, `plugins/Chatalyst/`, etc.

> [!WARNING]
> Sin Kaku, ningún plugin de la familia arranca. El servidor carga cada uno igualmente, y es el propio plugin quien escribe en la consola un aviso que dice que falta Kaku y dónde descargarlo, y después se desactiva. Ninguno de sus comandos queda registrado hasta que arranque. Añade `Kaku-<versión>.jar` y reinicia. El aviso exacto está en [Problemas comunes](troubleshooting.md).

> [!NOTE]
> ¿Vendes rangos u objetos con Tebex? La [tienda y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html) son parte de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html), no de Chatalyst: pon también `Ichiba-<versión>.jar` en `plugins/`. Para ellos no hace falta Chatalyst.

> [!NOTE]
> En el primer arranque Paper descarga unas librerías: un motor de scripts para Chatalyst y los drivers de SQLite y MySQL para Kaku. El servidor necesita internet para esa única descarga. Los ajustes del almacenamiento están en `plugins/Kaku/config.yml`, no en la carpeta de Chatalyst: mira [Almacenamiento y base de datos](storage.md).

## Paso 2: la licencia (solo los plugins de pago)

Chatalyst, Ichiba, Matsuri y Mamori son de pago, y cada uno tiene su propia licencia. Kaku, Kanban, Kazari, Mado y Hashi son gratuitos y no tienen licencia: para ellos sáltate este paso.

¿Lo compraste en BuiltByBit? No tienes que hacer nada: deja `License.Key` vacío. Cada plugin de pago comprueba tu compra con BuiltByBit al arrancar el servidor.

Si el autor te dio una clave personal, abre el `config.yml` del plugin para el que se emitió (`plugins/Chatalyst/config.yml`, `plugins/Ichiba/config.yml`, `plugins/Matsuri/config.yml` o `plugins/Mamori/config.yml`), pégala entre las comillas y reinicia. Una clave solo desbloquea su propio plugin:

```yaml
License:
  Key: ""
```

La misma clave sirve en todos los servidores que llevas, incluidos los de prueba. Mira [Licencia y activación](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html) y [qué cuenta como tu red](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html#que-cuenta-como-tu-red).

## Paso 3: reinicia y comprueba

Reinicia el servidor y mira la consola. Debe salir primero el banner de Kaku y después el de cada plugin que añadiste, sin errores en rojo. Si añadiste Chatalyst, entra y escribe algo en el chat: ya usa el formato de Chatalyst.

Unos comandos te ayudan a comprobar que todo va bien:

| Comando | Qué te dice |
|---|---|
| `/kaku` | Qué plugins de la familia hay instalados y si cada uno está `en marcha`. Ejecútalo primero. Mira [Gestionar la familia](family.md). |
| `/kaku doctor` | Pide a cada plugin de la familia que se revise y señala los errores. |
| `/cht features` | Con Chatalyst: lista cuáles de sus funciones están encendidas y cómo activar el resto. |

`/kaku` y `/kaku doctor` necesitan `kaku.admin`. `/cht` es la forma corta de `/chatalyst`, y `/cht features` necesita `chatalyst.admin` (los operadores tienen ambos). Si un plugin dice `no arrancó`, lee la consola desde el principio: dice por qué.

## Plugins opcionales

Aparte de Kaku, ningún plugin de la familia necesita otro plugin. Si ya usas estos plugins, la familia los detecta al arrancar y los aprovecha:

| Plugin | Qué añade |
|---|---|
| LuckPerms | Prefijo, sufijo, grupo y color del rango en el chat. |
| PlaceholderAPI | `%placeholders%` de otros plugins dentro de tus formatos. El formato de fábrica usa `%luckperms_prefix%`. |
| Vault | El dinero en la tarjeta del chat y en el mercado de [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html). |
| TAB | Apodos y placeholders de Chatalyst en la lista de jugadores. |

La lista completa está en [Integraciones](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/integrations.html).

## Otros plugins de la familia

La familia tiene nueve plugins, cada uno en su propio jar y con su propia carpeta: Kaku, Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi y Kazari. Cada uno pide solo Kaku, y ninguno exige a otro, así que añades solo los que quieras:

| Jar | Añade | Su carpeta |
|---|---|---|
| `Chatalyst-<versión>.jar` | El chat: [formatos](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/formats.html), [canales](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/channels.html), [menciones](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/mentions.html), [mensajes privados](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/private-messages.html), el [filtro del chat](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/chat-filter.html) y los [apodos](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/nicknames.html). Mira [Qué es Chatalyst](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/overview.html) | `plugins/Chatalyst/` (se recarga con `/chatalyst reload`) |
| `Mamori-<versión>.jar` | La moderación del staff: [muteos, baneos y puntos de advertencia](https://kazuo404.github.io/Chatalyst-source/mamori/es/punishments.html), la [suite de staff](https://kazuo404.github.io/Chatalyst-source/mamori/es/staff-suite.html) (`/staff`, congelar, vanish), los [reportes](https://kazuo404.github.io/Chatalyst-source/mamori/es/reports.html) y la detección. Chatalyst no trae nada de esto: sin Mamori no hay `/ban`, `/mute` ni `/staff`. Mira [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html) | `plugins/Mamori/` (se recarga con `/mamori reload`) |
| `Ichiba-<versión>.jar` | [Casa de subastas e intercambio](https://kazuo404.github.io/Chatalyst-source/ichiba/es/market.html), [ranking de dinero](https://kazuo404.github.io/Chatalyst-source/ichiba/es/economy.html), [cajas de regalo](https://kazuo404.github.io/Chatalyst-source/ichiba/es/gifts.html), [alquiler de ventajas](https://kazuo404.github.io/Chatalyst-source/ichiba/es/rentals.html) y la [tienda de objetos y Tebex](https://kazuo404.github.io/Chatalyst-source/ichiba/es/store.html). Mira [Ichiba](https://kazuo404.github.io/Chatalyst-source/ichiba/es/ichiba.html) | `plugins/Ichiba/` (se recarga con `/ichiba reload`) |
| `Matsuri-<versión>.jar` | [Preguntas del chat](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html#preguntas-del-chat), [sorteos](https://kazuo404.github.io/Chatalyst-source/matsuri/es/giveaways.html) y [eventos programados](https://kazuo404.github.io/Chatalyst-source/matsuri/es/events.html). Mira [Matsuri](https://kazuo404.github.io/Chatalyst-source/matsuri/es/matsuri.html) | `plugins/Matsuri/` (se recarga con `/matsuri reload`) |
| `Kanban-<versión>.jar` | Lo que ven los jugadores: la lista de jugadores (tab), los [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html), las [etiquetas y títulos](https://kazuo404.github.io/Chatalyst-source/kanban/es/tags.html) y los [carteles flotantes](https://kazuo404.github.io/Chatalyst-source/kanban/es/signs.html). Mira [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) | `plugins/Kanban/` (se recarga con `/kanban reload`) |
| `Mado-<versión>.jar` | El [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html), para manejar el servidor desde un navegador. De Mamori salen sus sanciones y reportes, y de Chatalyst su chat. El personal recibe el código de entrada con `/mado panel`, o con `/chatalyst panel` si Chatalyst está instalado. Mira [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html) | `plugins/Mado/` (se recarga con `/mado reload`) |
| `Hashi-<versión>.jar` | El [bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html): puente de chat, vinculación de cuentas y rangos en Discord | `plugins/Hashi/` (se recarga con `/hashi reload`) |
| `Kazari-<versión>.jar` | [Cosméticos de partículas](https://kazuo404.github.io/Chatalyst-source/kazari/es/kazari.html) gratuitos: auras y estelas | `plugins/Kazari/` (se recarga con `/kazari reload`) |

Ponlos en `plugins/` junto a Kaku y reinicia. Cada uno enseña su propio banner después del de Kaku. Si actualizas desde un Chatalyst antiguo que ya traía estas funciones, copian tus ajustes la primera vez que arrancan: mira [Actualizar](upgrading.md#funciones-que-pasan-a-otro-plugin-de-la-familia).

> [!TIP]
> ¿Sin PlaceholderAPI? Abre `plugins/Chatalyst/formats/chat.yml`, cambia `%luckperms_prefix%` por `{player_prefix}` y `%luckperms_suffix%` por `{player_suffix}`. Así el rango se lee directamente de LuckPerms o Vault.

## Siguiente paso

Tu chat ya funciona. Sigue con [Tu primer chat](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/first-chat.html) para dejarlo a tu gusto.