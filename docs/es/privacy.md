# Privacidad

Qué envían los plugins de pago de la familia Kaku fuera de tu servidor, quién lo recibe, cuánto tiempo se guarda y cómo pedir que se borre.

Esta página explica los datos que llegan al autor o a BuiltByBit por tu licencia. No cubre lo que tu propio servidor guarda sobre tus jugadores. Esos datos se quedan en tu servidor y tú decides qué conservar. Mira [Espía y registros](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/spying.html) y [Almacenamiento y base de datos](storage.md).

La comprobación de licencia que se describe más abajo es de los plugins de pago: Chatalyst, Ichiba, Matsuri y Mamori. Cada uno tiene su propia licencia y lee su propio `License.Key` en su `config.yml` (`plugins/Chatalyst/config.yml`, `plugins/Ichiba/config.yml`, `plugins/Matsuri/config.yml` o `plugins/Mamori/config.yml`). La comprobación de actualizaciones solo la tiene Chatalyst. Kaku, Kanban, Kazari, Mado y Hashi son gratuitos, no tienen ninguna de las dos y no envían nada al autor. Mira [Licencia y activación](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/license.html). Las conexiones opcionales con otros servicios están [más abajo](#conexiones-de-las-funciones-opcionales).

## Quién es responsable

DevKazuo hace Chatalyst y el resto de la familia Kaku. Para cualquier duda o petición de privacidad, abre un ticket en el [Discord de Kazuo Community](https://discord.gg/uWTNeBmMT3).

## Comprado en BuiltByBit

No se envía nada al autor. Tu servidor solo contacta con BuiltByBit:

- **Comprobación de licencia:** una vez al arrancar, con el id del recurso y tu id de miembro de BuiltByBit. Cada plugin de pago comprueba su propio recurso.
- **Comprobación de actualizaciones (solo Chatalyst):** al arrancar, si `Updates.Check` es `true`. Pregunta a BuiltByBit cuál es la última versión, o a tu propia dirección si rellenas `Updates.Url`. Pon `Updates.Check` en `false` en `plugins/Chatalyst/config.yml` para apagarla.

BuiltByBit trata estas peticiones según su propia política de privacidad. Cada plugin de pago guarda en tu servidor la última respuesta firmada para poder arrancar durante una caída de BuiltByBit.

## Claves que da el autor

Si usas una clave del autor en un plugin de pago, ese plugin contacta con el servicio de licencias del autor al arrancar, cada 6 horas y una vez al día. Este servicio funciona en Cloudflare y publica avisos en un canal privado de Discord.

| Dato | Para qué |
|---|---|
| La clave de licencia completa (de ella se leen su id, el nombre del comprador y el id de Discord) | Comprobar que la clave es válida y saber qué licencia se está usando |
| Id de instalación aleatorio | Distinguir las instalaciones |
| IP y puerto del servidor, más la ubicación aproximada (ciudad, región, país) y el proveedor de red que Cloudflare deduce de esa IP | Detectar una clave compartida o filtrada |
| Versiones del servidor, del plugin y de Java, sistema operativo, núcleos y límite de memoria | Soporte e identificar la copia |
| Modo online, jugadores conectados, límite de jugadores y MOTD | Distinguir los servidores |

Nunca se envían nombres ni IP de jugadores, mensajes de chat ni archivos de tu servidor.

## Cuánto tiempo se guarda

| Dónde | Qué | Se conserva |
|---|---|---|
| Servicio de licencias | Registros de instalación de una clave | Se borran 30 días después de la última vez que se vio la instalación, con un máximo de 50 por clave |
| Servicio de licencias | Registro de la clave (comprador, id, fecha de emisión, id de Discord) | Mientras exista la clave |
| Servicio de licencias | Contadores de avisos por hora | 2 horas |
| Canal privado de Discord | Avisos de instalación, arranque y actividad | Se borran solos a los 30 días |
| Canal privado de Discord | Alertas de claves revocadas, claves compartidas y jars modificados | Se borran solas al año |
| Canal privado de Discord | Registros de licencias emitidas | Mientras exista la licencia |
| Soporte | Transcripciones de tickets en un canal privado del staff | Se borran solas al año |

## Conexiones de las funciones opcionales

Algunas funciones que vienen apagadas contactan con otros servicios cuando las enciendes. Vale para cualquier copia:

| Función | Con quién contacta tu servidor |
|---|---|
| [Modo anónimo](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/anonymous.html) | Mojang, para descargar las skins de las cuentas de disfraz. |
| [Panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) (Mado) con `Panel.Textures.Download: true` | Mojang, para descargar una vez el cliente de Minecraft y sacar sus texturas. |
| [Panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) (Mado) | El servidor de texturas de Mojang (textures.minecraft.net), para mostrar la skin de un jugador. |
| [Panel web](https://kazuo404.github.io/Chatalyst-source/mado/es/web-panel.html) (Mado) con `Panel.Discord_OAuth` rellenado | Discord, para el botón «Iniciar sesión con Discord». |
| [Bot de Discord](https://kazuo404.github.io/Chatalyst-source/hashi/es/discord-bot.html) | Discord. Algunos de sus mensajes usan imágenes de cabezas de mc-heads.net. |
| [Hologramas](https://kazuo404.github.io/Chatalyst-source/kanban/es/kanban.html) (Kanban) con una imagen de una dirección web | Esa dirección, para descargar la imagen. Se rechazan las direcciones de redes privadas. |

## Jars modificados

Si falla la comprobación de integridad de un plugin de pago, el plugin intenta avisar una vez al servicio de licencias antes de negarse a arrancar. El aviso lleva lo que haya en su `License.Key` y los mismos datos del servidor de la lista anterior. Solo se conserva si esa clave es válida. Sin una clave válida se descarta.

## Tus opciones

Usa una copia de BuiltByBit si no quieres ningún contacto con el autor. Para ver o borrar lo que hay guardado sobre tu clave o tus tickets, abre un ticket. Podemos conservar lo necesario para saber si una clave fue revocada o para atender una disputa.

El uso de Discord, BuiltByBit y Cloudflare también está sujeto a sus propias políticas de privacidad.