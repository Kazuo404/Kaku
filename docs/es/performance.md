# Rendimiento

Cómo mantiene Chatalyst tu servidor rápido, cómo ver su coste en vivo con /cht perf y qué ajustes importan en servidores grandes.

Chatalyst está hecho para no cargar el hilo principal de tu servidor y para ejecutar solo las funciones que enciendes. La mayoría de servidores nunca necesitan tocar nada de aquí. Esta página explica qué hace por ti y qué revisar si tu servidor es grande.

## Míralo en vivo

```text
/cht perf
```

Enseña una captura en vivo de lo que está haciendo Chatalyst y de cuánto cuesta. Necesita `chatalyst.admin`. Si una de tus reglas tiene una expresión regular lenta, la captura te avisa. Para comprobar que todos los plugins de la familia han arrancado bien, usa `/kaku doctor`.

## Qué hace Chatalyst por ti

| | |
|---|---|
| Se construye una vez por mensaje | Cada línea de chat se construye una sola vez, y luego solo se ajustan las partes pequeñas de cada jugador (permisos, menciones, idioma). |
| Se guarda en segundo plano | Los datos de los jugadores se guardan en memoria y se escriben en disco o en la base de datos por lotes, fuera del hilo principal. |
| Apagado hasta que lo necesitas | Cada extra viene apagado, así no se ejecuta nada que no hayas elegido. |
| Consultas en caché | Las regiones, las parties y los rangos se guardan en caché para que el chat nunca espere a otro plugin. |
| Preparado para Folia | El trabajo se reparte por regiones, así escala en Folia. |

## Ajustes que importan en servidores grandes

| Ajuste | Archivo | Consejo |
|---|---|---|
| Extras sin usar | varios | Deja apagado lo que no uses. `/cht features` enseña qué está encendido. |
| `Spy.Commands.Enabled` | `players.yml` | Apagado de fábrica. El espía de comandos se ejecuta con cada comando. |
| `Log.Keep_Days` | `moderation.yml` | 30 de fábrica. Menos días significa una carpeta de registros más pequeña. |
| `Scripting.Enabled` | `integrations.yml` | Apagado de fábrica. Si usas variables `js:`, hazlas cortas. |
| Reglas con regex | `rules.yml` | Los patrones sencillos son rápidos. `/cht perf` avisa de los lentos. |
| `Tab_Interval_Ticks` | `plugins/Kanban/nametag.yml` | Los nombres animados del tab se reenvían a todos; súbelo en redes grandes (mínimo 6). |
| `Database.Shared_Refresh_Seconds` | `plugins/Kaku/config.yml` | 30 de fábrica. Solo es una red de seguridad para bases de datos compartidas; los cambios ya llegan al momento por el proxy o Redis. |

## Resultados medidos

Prueba de carga en Folia 1.21.11 build 14, el 2026-10-31, con 40 jugadores simulados en una región. Caminaron, enviaron unos 5 mensajes por segundo en total y usaron `/msg`, `/r`, `/ch list` e `/ignore` durante 4 minutos. El servidor corrió en Windows en un PC de escritorio, que también movía los bots, con Java 25 y 3 GB de memoria.

| Configuración | TPS de la región más baja | Uso medio de la región | Desconexiones | Errores |
|---|---|---|---|---|
| Sin Chatalyst | 19,99 | 12,2 % | 0 | 0 |
| Chatalyst con 45 de 55 funciones activas | 19,99 | 18,4 % | 0 | 0 |
| Chatalyst con menos extras activos | 20,00 | 22,6 % | 0 | 0 |

Los TPS se mantuvieron en 20 en todas las pruebas. Las cifras de uso salen de pruebas cortas y varían entre ejecuciones: la configuración con menos extras dio más que la que tenía más, así que tómalas como un rango aproximado, no como el coste exacto de cada función. La prueba usó jugadores simulados, no una comunidad real.

## En una red

Con un MySQL compartido, usa el puente del proxy o Redis para que los cambios lleguen al momento a los demás servidores, y deja `Database.Shared_Refresh_Seconds` en su valor de fábrica. Mira [Almacenamiento y base de datos](storage.md) y [Redes con proxy y Redis](network.md).