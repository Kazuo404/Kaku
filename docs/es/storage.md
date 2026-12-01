# Almacenamiento y base de datos

Dónde guardan sus datos los plugins de la familia. Kaku es el dueño del almacenamiento, con YAML por defecto, SQLite para un servidor o MySQL para compartir datos en una red.

Los plugins de la familia guardan datos de los jugadores como muteos, advertencias, apodos, colores de chat, preferencias, correo, reportes y compras. De serie usan archivos YAML y no necesitan nada más. Para servidores grandes puedes pasar a SQLite y, en una red, apuntar todos los servidores a la misma base de datos MySQL o MariaDB para que compartan los datos.

Lo que elijas no cambia cómo funciona ninguna función; solo dónde se guardan los datos.

## Kaku es el dueño del almacenamiento

El almacenamiento es de **Kaku**, el core gratuito, y sus ajustes están en `plugins/Kaku/config.yml`. Hay un solo almacenamiento por servidor, y todos los plugins de la familia leen y escriben a través de él. Lo configuras una vez, en un solo sitio.

Las versiones antiguas guardaban estos ajustes en `plugins/Chatalyst/config.yml`. Si actualizas desde una de ellas, mira [actualizar desde Chatalyst 1.0.0](#actualizar-desde-chatalyst-100). Un servidor nuevo no tiene nada que mover: Kaku crea su propio archivo.

Kaku trae los controladores de SQLite y MySQL (Paper los descarga para Kaku en el primer arranque), así que no tienes nada que instalar.

## Elegir dónde guardar

| Sistema | Ajuste | Ideal para |
| --- | --- | --- |
| YAML | `Enabled: false` (por defecto) | Servidores pequeños y medianos. Archivos en la carpeta de datos (mira [dónde están los datos](#dónde-están-los-datos)) |
| SQLite | `Enabled: true`, `Type: SQLITE` | Un solo servidor con muchos datos. Un archivo, `chatalyst.db`, en la carpeta de datos, sin servidor de base de datos |
| MySQL / MariaDB | `Enabled: true`, `Type: MYSQL` | Redes que quieren compartir datos entre servidores |

## Configuración

En `plugins/Kaku/config.yml`:

```yaml
Database:
  Enabled: false
  Type: SQLITE
  Host: localhost
  Port: 3306
  Database: chatalyst
  User: root
  Password: ""
  SSL_Mode: PREFERRED
  Network_Shared: true
  Shared_Refresh_Seconds: 30
  Server_Id: ""
  Import_Yaml_On_Start: true
  Data_Folder: ""
```

| Opción | Por defecto | Qué hace |
| --- | --- | --- |
| `Enabled` | `false` | `false` guarda todo en archivos YAML |
| `Type` | `SQLITE` | `SQLITE` o `MYSQL` |
| `Host` / `Port` / `Database` / `User` / `Password` | `localhost` / `3306` / `chatalyst` / `root` / `""` | Conexión a MySQL |
| `SSL_Mode` | `PREFERRED` | `DISABLED`, `PREFERRED`, `REQUIRED`, `VERIFY_CA` o `VERIFY_IDENTITY`. `PREFERRED` usa TLS si el servidor lo ofrece. Usa `REQUIRED` o más para un MySQL remoto |
| `Network_Shared` | `true` | Con un MySQL compartido: `true` comparte los datos entre servidores, `false` mantiene separados los de cada servidor |
| `Shared_Refresh_Seconds` | `30` | Cada cuánto se vuelve a leer una base de datos compartida, como red de seguridad |
| `Server_Id` | `""` | El nombre de este servidor para el almacenamiento. Vacío crea uno al azar y lo guarda en `server-id.txt` dentro de la carpeta de datos |
| `Import_Yaml_On_Start` | `true` | Copia tus datos YAML a la base de datos en el primer arranque con ella. Mira [pasar de YAML a una base de datos](#pasar-de-yaml-a-una-base-de-datos) |
| `Data_Folder` | `""` | Dónde están los archivos de datos, relativa a la carpeta del servidor. Vacía deja que Kaku lo decida una vez y escriba aquí la respuesta. Mira [dónde están los datos](#dónde-están-los-datos) |

## Dónde están los datos

`Data_Folder` contiene los archivos YAML, el archivo de SQLite `chatalyst.db` y `server-id.txt`. Kaku lo decide **una sola vez**, en su primer arranque, y escribe la respuesta en `Data_Folder` para que nunca cambie sola:

- **`plugins/Chatalyst/data`** si Chatalyst ya tenía datos ahí. Un servidor actualizado conserva sus datos exactamente donde estaban. No se mueve ni se copia nada.
- **`plugins/Kaku/data`** en un servidor nuevo.

La consola dice cuál ha elegido:

```text
Storage data folder: plugins/Chatalyst/data (the data Chatalyst already had stays where it is; nothing was moved or copied). Saved as Database.Data_Folder in config.yml.
```

Un servidor nuevo dice en su lugar `Storage data folder: plugins/Kaku/data (new). Saved as Database.Data_Folder in config.yml.`

> [!WARNING]
> Cambia `Data_Folder` solo con el servidor parado, y solo después de mover tú los archivos. Kaku nunca los mueve por ti. Un cambio necesita reiniciar del todo.

## Identificador del servidor

Algunos datos pertenecen a un solo servidor, así que cada uno necesita un nombre. Si dejas `Server_Id` vacío, Kaku crea uno la primera vez que hace falta y lo escribe en `server-id.txt` dentro de la carpeta de datos (`plugins/Chatalyst/data/server-id.txt` en un servidor actualizado, `plugins/Kaku/data/server-id.txt` en uno nuevo).

> [!WARNING]
> Copia `server-id.txt` junto con el resto de la carpeta de datos cuando muevas un servidor. Sin él, el servidor recibe un nombre nuevo y no encuentra sus propios datos. No lo copies a un segundo servidor que use la misma base de datos: dos servidores nunca deben tener el mismo nombre.

## Modo red

Con varios servidores en el mismo MySQL, `Network_Shared` decide cómo se comportan:

- **`true`**: reportes, muteos, apodos, correo, tickets y preferencias son los mismos en todos los servidores. Lo mejor para una red.
- **`false`**: cada servidor guarda sus propios datos en la misma base de datos, separados por `Server_Id`.

Cada servidor necesita su propio `Server_Id`, automático o escrito por ti. Incluso compartiendo, algunos datos se quedan por servidor a propósito, como el [mercado](https://kazuo404.github.io/Chatalyst-source/ichiba/es/market.html), para que la misma publicación no se pueda vender en dos servidores.

Compartiendo, cada servidor vuelve a leer la base de datos cada `Shared_Refresh_Seconds`. Añade [Redis](network.md#redis) para que los cambios lleguen al instante: un reporte atendido en un servidor se ve en los demás en el momento.

SQLite siempre es por servidor, porque es un archivo local.

## Cómo se protegen los datos

- **Escrituras por lotes.** Los cambios actualizan la memoria al instante y se escriben en segundo plano cada pocos segundos. Un lote que falla se queda en cola y se reintenta, y al apagar se escribe todo.
- **Sin cambios perdidos entre servidores.** Las operaciones que dos servidores podrían hacer a la vez (atender un reporte, responder un ticket, añadir correo) se comprueban contra la base de datos y se reintentan con el valor nuevo en lugar de pisarlo.
- **Archivos atómicos.** Los YAML se escriben primero en un archivo temporal y luego se mueven a su sitio, así que un cierre inesperado nunca deja un archivo a medias. Un archivo que no se puede leer se guarda como `<nombre>.corrupt-<hora>.yml` en lugar de sobrescribirse.
- **Falla cerrado al arrancar.** Si no se puede conectar a la base de datos configurada, Kaku no arranca con archivos YAML vacíos. Eso crearía una segunda versión vacía de tus datos y podría pisar la buena cuando MySQL vuelva. Mira [cuando Kaku no arranca](#cuando-kaku-no-arranca).

## Recargar y reiniciar

Después de editar `plugins/Kaku/config.yml`, ejecuta `/kaku reload`. Comprueba el archivo antes de leerlo: si tiene un error, no se recarga nada y el comando te lo dice.

Estos cambios de MySQL se aplican en vivo, sin reiniciar: `Host`, `Port`, `Database`, `User`, `Password`, `SSL_Mode` y `Shared_Refresh_Seconds`. Kaku pausa el almacenamiento un momento, escribe todo lo pendiente, prueba la nueva conexión y cambia a ella. Si algo falla, se restaura la conexión anterior. Cada plugin de la familia refresca sus datos tras el cambio.

Estos necesitan reiniciar el servidor, porque cambian dónde están los datos o cómo se llaman: `Enabled`, `Type`, `Network_Shared`, `Server_Id` y `Data_Folder`. La recarga te lo dice y mantiene activo el almacenamiento actual.

| Lo que ves | Qué significa |
| --- | --- |
| `Kaku's config.yml was reloaded.` | Se leyó el archivo y nada de la conexión cambió. |
| `Storage: reconnected to the new database settings; every plugin refreshed its data.` | Los nuevos ajustes de MySQL funcionan y están en uso. |
| `Storage: Database.Type changed. That decides where the data lives, so it only applies after a full server restart.` | Cambiaste `Type` (u otro ajuste de la lista de arriba). Reinicia el servidor. |
| `Storage: the new database settings did not work; the previous connection is still in use (see the console).` | Los ajustes nuevos fallaron. La conexión anterior sigue funcionando. Corrígelos y recarga otra vez. |

`/chatalyst reload` ya no toca el almacenamiento: solo recarga los archivos propios de Chatalyst.

## Pasar de YAML a una base de datos

Haz una copia de seguridad del servidor, pon `Database.Enabled: true` en `plugins/Kaku/config.yml` y reinicia. Con `Import_Yaml_On_Start: true`, Kaku copia cada archivo de la carpeta de datos a la base de datos antes de que ningún plugin lo lea.

- Tus archivos YAML nunca se modifican ni se borran.
- Lo que ya esté en la base de datos nunca se sobrescribe. Un valor distinto se conserva y se informa como conflicto.
- Cada archivo se copia entero o nada, y una sola vez.

| Comando | Qué hace |
| --- | --- |
| `/kaku storage status` | Enseña qué archivos están importados y cuáles faltan. |
| `/kaku storage import --dry-run` | Enseña lo que haría una importación, sin escribir. |
| `/kaku storage import` | Importa los archivos pendientes. |
| `/kaku storage import --changed` | Añade además las entradas nuevas de archivos editados después de importarlos. |

Estos comandos necesitan `kaku.admin` o `chatalyst.admin` (los operadores tienen ambos). `/chatalyst storage` y `/kaku storage` son **el mismo comando**, con un solo candado: dos importaciones nunca corren a la vez (la segunda responde `Hay otra tarea de almacenamiento en marcha; prueba de nuevo en un momento.`). Después de importar, cada plugin de la familia refresca sus datos, no solo Chatalyst. Reinicia el servidor después de importar con un comando, para que cada función arranque con los datos importados. Pon `Import_Yaml_On_Start: false` para importar solo con el comando.

## Actualizar desde Chatalyst 1.0.0

Chatalyst 1.0.0 guardaba la sección `Database` en `plugins/Chatalyst/config.yml`. Ahora vive en Kaku. No tienes que hacer nada, pero esto es lo que pasa:

1. **La primera vez que arranca el Kaku nuevo**, copia la sección `Database` entera de `plugins/Chatalyst/config.yml` a `plugins/Kaku/config.yml`. La consola dice:

   ```text
   Imported the Database section from plugins/Chatalyst/config.yml into plugins/Kaku/config.yml. Nothing was removed from plugins/Chatalyst; from now on the storage settings live in Kaku's file (/kaku reload).
   ```

   Kaku deja un archivo pequeño, `plugins/Kaku/.imported-from-chatalyst`, para recordar que ya está hecho. La importación ocurre una sola vez.
2. **No se borra nada** de `plugins/Chatalyst/` y **no se mueve ningún dato**. Los datos se quedan donde estaban (mira [dónde están los datos](#dónde-están-los-datos)).
3. **Desde entonces se ignora la copia del `config.yml` de Chatalyst.** Si difiere de la de Kaku, Kaku te avisa al arrancar y con `/kaku reload`, y `/chatalyst reload` se lo dice igual a quien lo ejecute. Cambia los ajustes en el archivo de Kaku. Puedes borrar la sección `Database` antigua del archivo de Chatalyst cuando quieras; no hace nada.

Si la importación no puede terminar, Kaku deja `plugins/Kaku/.chatalyst-import-pending` y lo vuelve a intentar en el siguiente arranque.

### Si borras el config de Kaku

No borres `plugins/Kaku/config.yml`. Si lo haces, Kaku mira la copia de `plugins/Chatalyst/config.yml`:

- **Dice MySQL o SQLite (`Enabled: true`).** Kaku **no** arranca, porque arrancar sobre archivos YAML vacíos escondería tus datos reales. Restaura `plugins/Kaku/config.yml` desde tu copia de seguridad, o borra `plugins/Kaku/.imported-from-chatalyst` y reinicia para importar otra vez la copia de Chatalyst.
- **Dice YAML.** Kaku recrea el `config.yml` de fábrica y escribe un aviso en la consola. No se pierde nada, porque el de fábrica usa YAML.

## Cuando Kaku no arranca

Si Kaku no puede abrir el almacenamiento, no arranca, y **tampoco arranca ningún plugin de la familia**, porque todos necesitan a Kaku y su almacenamiento. Kaku escribe un bloque como este en la consola:

```text
Kaku did NOT start.
Kaku could not open its storage (MYSQL, data folder ...): ...
```

Detrás va el motivo, y la contraseña de la base de datos nunca se muestra. Los demás plugins dicen entonces `Kaku is installed but did not start: see its own lines above.` y no escriben nada.

Estas son las causas habituales:

| Causa | Qué hacer |
| --- | --- |
| El servidor MySQL está caído, o `Host`, `Port`, `User` o `Password` están mal | Arregla la base de datos o los valores de `plugins/Kaku/config.yml` y reinicia. |
| `plugins/Kaku/config.yml` tiene un error de YAML | Corrige la línea, o borra el archivo para recuperar el de fábrica (lee antes [la sección de arriba](#si-borras-el-config-de-kaku)), y reinicia. |
| En la primera importación, `plugins/Chatalyst/config.yml` existe pero no se puede leer | Kaku no va a adivinar dónde están tus datos. Repara ese archivo, o crea tú `plugins/Kaku/config.yml` con la sección `Database` correcta, y reinicia. |

No se escribe ni se cambia nada mientras Kaku se niega a arrancar. Arregla la causa y reinicia.

## Otros cambios de sistema

> [!WARNING]
> La importación solo va de YAML a una base de datos. Pasar de SQLite a MySQL, o de una base de datos de vuelta a YAML, **no** copia tus datos. Haz antes una copia de seguridad, o empezarás con los datos de los jugadores vacíos o antiguos en el sistema nuevo.

## Otras carpetas

| Carpeta | Qué contiene |
| --- | --- |
| La carpeta de datos (`Data_Folder`) | Los datos de los jugadores al usar YAML, el archivo de SQLite `chatalyst.db` y `server-id.txt` |
| `plugins/Chatalyst/logs/` | Registros diarios de auditoría `chat-AAAA-MM-DD.log` (ver [espía y registros](https://kazuo404.github.io/Chatalyst-source/chatalyst/es/spying.html#registros-del-chat)) |

## Límites

- El único paso automático es de YAML a SQLite o MySQL.
- Una base de datos compartida sin Redis muestra los cambios de otros servidores como mucho tras `Shared_Refresh_Seconds`, no al instante.
- Los matrimonios, con su cofre y su saldo compartidos, se guardan por servidor: aunque la base de datos sea compartida, una pareja casada en un servidor no lo está en los demás.