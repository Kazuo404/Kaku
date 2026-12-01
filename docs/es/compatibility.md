# Compatibilidad y conflictos

Qué servidores y versiones soporta la familia Kaku, cómo comparte el chat con otros plugins y cómo resolver los conflictos de comandos.

Esta página responde dos preguntas: si la familia de plugins Kaku funcionará en tu servidor y cómo se lleva con los plugins que ya tienes. La mayoría de servidores no necesitan cambiar nada. Sigue leyendo si otro plugin también formatea el chat o usa los mismos nombres de comando.

## Servidores soportados

| | Soportado |
|---|---|
| Software del servidor | Paper, Purpur y Folia ([mira sus límites](#folia)). Spigot no está soportado. |
| Minecraft | De 1.21.1 a 26.3. |
| Java | Java 21 para 1.21.1 a 1.21.11. Java 25 para 26.1 y posteriores. |
| Proxies | Velocity y BungeeCord; mira [Redes con proxy y Redis](network.md). |
| Jugadores de Bedrock (Geyser) | Sí. Los menús no tienen objetos de relleno y las etiquetas de rango animadas (en [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)) pasan a la etiqueta fija. |

Todos los plugins de la familia (Chatalyst, Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi y Kazari) necesitan Kaku, el core gratuito: descárgalo de la [última versión publicada](https://github.com/Kazuo404/Kaku/releases/latest) y ponlo en `plugins/` junto a ellos. Si falta Kaku, el servidor carga cada plugin igualmente, y el plugin lo dice en la consola con el enlace de descarga y se desactiva. No necesita ningún otro plugin y no usa ProtocolLib. En el primer arranque Paper descarga unas librerías que la familia necesita (los controladores de la base de datos, por ejemplo), así que el servidor necesita internet para esa descarga.

## Folia

Todos los plugins de la familia están marcados como compatibles con Folia. Estas son las pruebas que lo respaldan, hechas en servidores reales el 2026-10-31 con el jar publicado de Chatalyst de antes del reparto, cuando aún era un único plugin todo en uno. Los reportes, muteos, congelar, vanish, expulsiones, baneos, `/invsee`, `/tpto` y `/tphere` iban en ese jar; hoy son de [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html), el plugin de moderación del staff:

| Servidor | Qué se probó | Resultado |
|---|---|---|
| Folia 1.21.11 build 14 | 45 de 55 funciones activas, 4 jugadores en regiones separadas: chat, menciones, mensajes privados, canales, correo, reportes, menús, muteos, congelar, vanish, expulsiones, baneos, `/invsee`, `/tpto` y `/tphere` entre regiones, `/cht reload` | Las 44 comprobaciones pasaron, sin errores en la consola |
| Folia 26.2 build 7 (beta) | Arranque, comprobación de licencia, `/cht doctor`, `/cht reload` y apagado limpio, sin jugadores | Sin errores de Chatalyst |

Límites en Folia:

- Folia no admite los teams del scoreboard, así que los [nametags](https://kazuo404.github.io/Chatalyst-source/kanban/es/nametags.html) clásicos de [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) se quedan apagados. Los nametags fancy funcionan, pero el nombre vanilla se ve detrás.
- El scoreboard lateral de [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) necesita PacketEvents en Folia, porque Folia no tiene API de scoreboard.
- Aún sin probar en Folia: MySQL, Redis, proxies, el bot de Discord, Tebex, la voz por proximidad y las integraciones con otros plugins. La tabla de arriba tampoco cubre Mamori como plugin aparte, ni Ichiba, Matsuri, Kanban, Mado, Hashi o Kazari. Comprueba que cada plugin que uses también admita Folia.

## Cómo trata Chatalyst cada mensaje

Paper deja que varios plugins miren un mensaje de chat por orden de prioridad. Chatalyst y sus plugins hermanos trabajan en estos pasos:

| Prioridad | Qué ocurre |
|---|---|
| LOWEST | Los muteos frenan el mensaje; las [reglas](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/rules-engine.html) lo bloquean o lo reescriben. |
| LOW | El filtro de insultos y el antispam frenan las palabrotas, las repeticiones y el flood; la ayuda gramatical corrige el texto; el enrutador de canales manda el mensaje a su canal. |
| NORMAL | Se construye el formato final y se envía a cada jugador. |
| HIGH | Los juegos de chat de Matsuri leen el mensaje ya terminado. |
| MONITOR | Las menciones hacen sonar su aviso, y el registro, el bot de Discord y el panel web reciben una copia. Aquí no se cambia nada. |

Los plugins que solo leen el chat (registros, puentes con Discord) funcionan bien a su lado. Un plugin que cancela un mensaje antes, por ejemplo un anticheat o un plugin de login, lo frena antes de que Chatalyst lo formatee, que es lo que quieres.

## Otros plugins de chat

Usa **un solo** plugin para formatear el chat. Si dos plugins formatean cada mensaje, gana el último y el chat sale roto o duplicado. Si te pasas a Chatalyst, quita el plugin de chat anterior o apaga su formato (por ejemplo, quita EssentialsX Chat).

Si prefieres mantener otro plugin para el formato, puedes apagar el formato de Chatalyst en `plugins/Chatalyst/chat.yml` y quedarte con sus filtros, canales y moderación:

```yaml
Chat:
  Enabled: false
```

Con el formato apagado, los [canales](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/channels.html) siguen filtrando quién lee cada cosa: un mensaje enviado a un canal con un atajo, un comando de canal o un canal fijado se queda en ese canal.

## Conflictos de comandos

A veces dos plugins registran el mismo comando, como `/msg` o `/nick`. Solo uno puede responder.

- Chatalyst, Ichiba y Matsuri cargan antes que EssentialsX a propósito y se quedan con los comandos que ofrecen (Chatalyst: `/msg`, `/nick`, `/me`, `/afk`...). EssentialsX conserva todos sus demás comandos, y sus propias versiones siguen disponibles como `/essentials:<comando>`.
- El correo es `/inbox`, así que nunca choca con el `/mail` de EssentialsX.
- Al arrancar, Chatalyst avisa de los comandos que responde otro plugin. Si es lo que quieres, añade el nombre a `Commands_Owned_Elsewhere` en `plugins/Chatalyst/config.yml` y el aviso deja de salir:

```yaml
Commands_Owned_Elsewhere: []
```

Por ejemplo `Commands_Owned_Elsewhere: [trade]` cuando otro plugin lleva los intercambios. `/kaku doctor` los sigue enseñando.

- Cualquier comando está siempre disponible con el nombre de su plugin delante, como `/chatalyst:msg`.
- La [suite de staff](https://kazuo404.github.io/Chatalyst-source/mamori/es/staff-suite.html) les quita `/ban`, `/kick` y `/vanish` a otros plugins solo mientras está encendida (`Staff_Moderation.Command_Priority` en `plugins/Mamori/staff.yml`; la suite es parte de [Mamori](https://kazuo404.github.io/Chatalyst-source/mamori/es/mamori.html)).

## Ocultar y bloquear comandos

| Herramienta | Ajuste | Qué hace |
|---|---|---|
| Filtro del tabulador | `Tab_Complete` en `chat.yml` (encendido) | Oculta del tabulador los comandos que los jugadores no deben ver, como `/plugins` y `/version`. |
| Bloqueador de comandos | `Command_Blocker` en `moderation.yml` (apagado) | Bloquea comandos por completo, sea cual sea el plugin dueño. |

El bloqueador de comandos viene con reglas para los comandos de información del servidor, de rendimiento y del mundo:

```yaml
Command_Blocker:
  Enabled: false
  Bypass_Permission: chatalyst.bypass.blocker
  Blocked:
    # Server info (plugins / version). The regex also covers namespaces like /bukkit:plugins.
    - "regex:(?i)/(\\w+:)?(plugins|pl|version|ver|about|icanhasbukkit|help|\\?)(\\s.*)?"
    # Performance / system info that could reveal setup.
    - "regex:(?i)/(\\w+:)?(timings|tps|mspt|lag|gc|memory|entities|spark|health|sysinfo)(\\s.*)?"
    # World info.
    - "regex:(?i)/(\\w+:)?(seed|datapack)(\\s.*)?"
  # Blocked for EVERYONE in game, operators and the bypass permission included: these can
  # only be run from the server console. Same entry format as Blocked. Use it for what not
  # even staff should launch from inside (e.g. "stop", "reload", "op", "deop").
  Blocked_For_Everyone: []
```

## Plugins con los que funciona Chatalyst

LuckPerms, Vault, PlaceholderAPI, TAB, EssentialsX, WorldGuard, Parties, ItemsAdder, Nexo, dynmap, Simple Voice Chat, Plasmo Voice, PacketEvents y Lib's Disguises se detectan solos cuando están instalados. Mira [Integraciones](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/integrations.html).