# Preguntas frecuentes

Respuestas cortas a lo que preguntan los dueños de servidores antes y después de instalar Chatalyst.

Respuestas rápidas a las preguntas más comunes. Para problemas con un síntoma claro, mira [Problemas comunes](troubleshooting.md).

## ¿Funciona en Spigot?

No. Chatalyst usa funciones de Paper, así que necesita Paper, Purpur o Folia. Mira [Compatibilidad y conflictos](compatibility.md).

## ¿Qué versiones de Minecraft y Java?

Minecraft de 1.21.1 a 26.3. Usa Java 21 para 1.21.1 a 1.21.11, y Java 25 para 26.1 y posteriores.

## ¿Necesito los otros plugins de la familia?

Solo Kaku, el núcleo gratuito sobre el que corren todos los plugins de la familia. Mamori, Ichiba, Matsuri, Kanban, Mado, Hashi y Kazari son jars aparte: añade solo los que quieras, en cualquier combinación. Mira [Instalación en 5 minutos](install.md) y [Gestionar la familia](family.md).

## ¿Necesito PlaceholderAPI o LuckPerms?

No, los dos son opcionales. Con LuckPerms, los rangos y sus colores salen solos en el chat. PlaceholderAPI añade `%placeholders%` de otros plugins. El formato de fábrica usa `%luckperms_prefix%`; sin PlaceholderAPI, cámbialo por `{player_prefix}`.

## ¿Puedo mantener mi plugin de chat actual?

Usa un solo plugin que formatee el chat, o se pelearán por cada mensaje. Los plugins de moderación y los demás no dan problema. Mira [Compatibilidad y conflictos](compatibility.md).

## ¿Sustituye a EssentialsX?

No. Funciona junto a EssentialsX. Chatalyst carga antes y se queda con los comandos de chat que ofrece (`/msg`, `/nick`, `/me`...); EssentialsX conserva todo lo demás. El correo está en `/inbox` para no chocar nunca con el `/mail` de Essentials.

## ¿Por qué hay tantas funciones apagadas?

A propósito. Una instalación nueva solo enciende el chat y sus protecciones, para que tu servidor ejecute solo lo que usas. `/cht features` lista los extras y cómo encender cada uno. Mira [Activar extras](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/features.html).

## ¿Puedo usar mis propios colores?

Sí. Los mensajes de fábrica usan los colores normales de Minecraft para encajar en cualquier servidor. Cámbialos en los archivos, con nombres de color, colores hex o degradados. Empieza por [Tu primer chat](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/first-chat.html).

## ¿Puedo moderar desde el navegador?

Sí, con el [panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html), que es el plugin [Mado](https://kazuo404.github.io/Chatalyst-source/mado/es/mado.html). Viene apagado.

## ¿Está en mi idioma?

Cada mensaje se traduce al idioma del Minecraft de cada jugador cuando existe su archivo de idioma. Vienen inglés y español, y puedes añadir más. Mira [Idiomas y mensajes](localization.md).

## ¿Los jugadores de Bedrock (Geyser) lo ven bien?

Sí. Los menús no tienen objetos de relleno, así quedan limpios en pantallas táctiles, y las etiquetas de rango animadas (parte de [Kanban](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html)) pasan a la etiqueta fija para los jugadores de Bedrock.

## ¿Funciona en una red de servidores?

Sí. Los canales de chat, los [mensajes privados](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/private-messages.html#entre-servidores), las herramientas del staff, el correo y la moderación se pueden compartir entre servidores con Velocity o BungeeCord, Redis y MySQL. Mira [Redes con proxy y Redis](network.md).

## ¿Va a hacer lento mi servidor?

Chatalyst hace su trabajo fuera del hilo principal siempre que puede y solo ejecuta las funciones que enciendes. `/cht perf` enseña una captura en vivo. Mira [Rendimiento](performance.md).

## ¿Envía datos a algún sitio?

Si lo compraste en BuiltByBit: nada al autor; las comprobaciones de licencia y de actualizaciones van a BuiltByBit, y algunas funciones opcionales contactan con sus propios servicios (mira [Privacidad](privacy.md)). Con una clave del autor: un aviso de licencia con el id de la clave, la dirección del servidor, versiones y datos parecidos del servidor, nunca jugadores, chat ni archivos. Mira [Licencia y activación](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html) y [Privacidad](privacy.md).

## ¿Kagi es el mismo bot de Discord que trae Chatalyst?

No. El bot de la familia, Hashi, lo creas tú para tu comunidad. Mira [Bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html). Kagi es el bot de soporte del [Discord de Kazuo Community](https://discord.gg/uWTNeBmMT3): lleva los tickets y las licencias que da el autor, no forma parte del plugin y nunca se conecta a tu servidor.

## ¿Dónde pido ayuda?

En la comunidad de Discord: https://discord.gg/uWTNeBmMT3.