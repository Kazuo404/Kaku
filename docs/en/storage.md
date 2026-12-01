# Storage & database

Where the plugins of the family keep their data. Kaku owns the storage, with YAML by default, SQLite for a single server, or MySQL to share data across a network, with safe live reloads.

The plugins of the family save player data such as mutes, warnings, nicknames, chat colors, toggles, mail, reports and purchases. Out of the box they use plain YAML files and need nothing else. For bigger servers you can switch to SQLite, and for a network you can point every server to the same MySQL or MariaDB database so the data is shared.

Your choice does not change how any feature works; only where the data lives.

## Kaku owns the storage

The storage belongs to **Kaku**, the free core, and its settings live in `plugins/Kaku/config.yml`. There is one storage per server, and every plugin of the family reads and writes through it. You set it up once, in one place.

Older versions kept these settings in `plugins/Chatalyst/config.yml`. If you are updating from one of them, see [updating from Chatalyst 1.0.0](#updating-from-chatalyst-100). A new server has nothing to move: Kaku creates its own file.

Kaku brings the SQLite and MySQL drivers (Paper downloads them for Kaku on the first start), so there is nothing for you to install.

## Choosing a backend

| Backend | Setting | Best for |
| --- | --- | --- |
| YAML | `Enabled: false` (default) | Small and medium servers. Files in the data folder (see [where the data lives](#where-the-data-lives)) |
| SQLite | `Enabled: true`, `Type: SQLITE` | A single server with a lot of data. One file, `chatalyst.db`, in the data folder, no database server needed |
| MySQL / MariaDB | `Enabled: true`, `Type: MYSQL` | Networks that want to share data between servers |

## Configuration

In `plugins/Kaku/config.yml`:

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

| Option | Default | What it does |
| --- | --- | --- |
| `Enabled` | `false` | `false` stores everything in YAML files |
| `Type` | `SQLITE` | `SQLITE` or `MYSQL` |
| `Host` / `Port` / `Database` / `User` / `Password` | `localhost` / `3306` / `chatalyst` / `root` / `""` | MySQL connection |
| `SSL_Mode` | `PREFERRED` | `DISABLED`, `PREFERRED`, `REQUIRED`, `VERIFY_CA` or `VERIFY_IDENTITY`. `PREFERRED` uses TLS when the server offers it. Use `REQUIRED` or stronger for a remote MySQL |
| `Network_Shared` | `true` | With a shared MySQL: `true` shares the data between servers, `false` keeps each server's data apart |
| `Shared_Refresh_Seconds` | `30` | How often a shared database is re-read as a safety net |
| `Server_Id` | `""` | This server's name for storage. Empty creates a random one and saves it in `server-id.txt` in the data folder |
| `Import_Yaml_On_Start` | `true` | Copies your YAML data into the database on the first start with it. See [moving from YAML to a database](#moving-from-yaml-to-a-database) |
| `Data_Folder` | `""` | Where the data files live, relative to the server folder. Empty lets Kaku decide once and write the answer here. See [where the data lives](#where-the-data-lives) |

## Where the data lives

`Data_Folder` holds the YAML files, the SQLite file `chatalyst.db` and `server-id.txt`. Kaku decides it **once**, on its first start, and writes the answer in `Data_Folder` so it never changes on its own:

- **`plugins/Chatalyst/data`** if Chatalyst already had data there. An updated server keeps its data exactly where it was. Nothing is moved or copied.
- **`plugins/Kaku/data`** on a new server.

The console says which one it chose:

```text
Storage data folder: plugins/Chatalyst/data (the data Chatalyst already had stays where it is; nothing was moved or copied). Saved as Database.Data_Folder in config.yml.
```

A new server says `Storage data folder: plugins/Kaku/data (new). Saved as Database.Data_Folder in config.yml.` instead.

> [!WARNING]
> Change `Data_Folder` only with the server stopped, and only after you have moved the files yourself. Kaku never moves them for you. A change needs a full restart.

## Server identity

Some data belongs to one server, so each server needs a name. If you leave `Server_Id` empty, Kaku creates one the first time it is needed and writes it to `server-id.txt` in the data folder (`plugins/Chatalyst/data/server-id.txt` on an updated server, `plugins/Kaku/data/server-id.txt` on a new one).

> [!WARNING]
> Copy `server-id.txt` along with the rest of the data folder when you move a server. Without it the server gets a new name and cannot find its own data. Do not copy it to a second server that shares the same database: two servers must never have the same name.

## Network mode

With several servers on the same MySQL, `Network_Shared` decides how they behave:

- **`true`**: reports, mutes, nicknames, mail, tickets and toggles are the same on every server. Best for one network.
- **`false`**: each server keeps its own data on the same database, kept apart by `Server_Id`.

Every server needs its own `Server_Id`, automatic or written by you. Even with sharing on, some data stays per server on purpose, such as the [market](https://kazuo404.github.io/Chatalyst-source/ichiba/en/market.html), so the same listing can never be sold on two servers.

With sharing on, each server re-reads the database every `Shared_Refresh_Seconds`. Add [Redis](network.md#redis) for instant updates: a report claimed on one server shows on the others right away.

SQLite is always per server, because it is a local file.

## How data is kept safe

- **Writes are batched.** Changes update memory at once and are written in the background every couple of seconds. A batch that fails stays queued and is retried, and everything is written on shutdown.
- **No lost updates between servers.** Operations that two servers might do at the same moment (claiming a report, replying to a ticket, adding mail) are checked against the database and retried with the new value instead of overwriting it.
- **Atomic files.** YAML files are written to a temporary file first and then moved into place, so a crash never leaves a half-written file. A file that cannot be read is kept as `<name>.corrupt-<time>.yml` instead of being overwritten.
- **Fail-closed on startup.** If the configured database cannot be reached, Kaku does not start with empty YAML files. That would create a second, empty version of your data and could overwrite the real one when MySQL comes back. See [when Kaku does not start](#when-kaku-does-not-start).

## Reload and restart

After editing `plugins/Kaku/config.yml`, run `/kaku reload`. It checks the file before reading it: if the file has a mistake, nothing is reloaded and the command tells you so.

These MySQL changes apply live, without a restart: `Host`, `Port`, `Database`, `User`, `Password`, `SSL_Mode` and `Shared_Refresh_Seconds`. Kaku pauses storage for a moment, writes everything pending, tests the new connection and switches to it. If anything fails, the previous connection is restored. Every plugin of the family refreshes its data after a switch.

These need a full server restart, because they change where the data is or how it is named: `Enabled`, `Type`, `Network_Shared`, `Server_Id` and `Data_Folder`. The reload tells you so and keeps the current storage active.

| What you see | What it means |
| --- | --- |
| `Kaku's config.yml was reloaded.` | The file was read and nothing about the connection changed. |
| `Storage: reconnected to the new database settings; every plugin refreshed its data.` | The new MySQL settings work and are in use. |
| `Storage: Database.Type changed. That decides where the data lives, so it only applies after a full server restart.` | You changed `Type` (or another setting from the list above). Restart the server. |
| `Storage: the new database settings did not work; the previous connection is still in use (see the console).` | The new settings failed. The old connection keeps working. Fix them and reload again. |

`/chatalyst reload` no longer touches the storage: it only reloads Chatalyst's own files.

## Moving from YAML to a database

Back up the server, set `Database.Enabled: true` in `plugins/Kaku/config.yml` and restart. With `Import_Yaml_On_Start: true`, Kaku copies each file in the data folder into the database before any plugin reads it.

- Your YAML files are never changed or deleted.
- Data already in the database is never overwritten. A different value is kept and reported as a conflict.
- Each file is copied completely or not at all, and only once.

| Command | What it does |
| --- | --- |
| `/kaku storage status` | Shows which files are imported and which are pending. |
| `/kaku storage import --dry-run` | Shows what an import would do, without writing. |
| `/kaku storage import` | Imports the pending files. |
| `/kaku storage import --changed` | Also adds new entries from files edited after their import. |

These commands need `kaku.admin` or `chatalyst.admin` (operators have both). `/chatalyst storage` and `/kaku storage` are **one and the same command**, with one lock: two imports can never run at once (the second one answers `Another storage task is still running; try again in a moment.`). After an import, every plugin of the family refreshes its data, not only Chatalyst. Restart the server after an import by command, so every feature starts from the imported data. Set `Import_Yaml_On_Start: false` to import only by command.

## Updating from Chatalyst 1.0.0

Chatalyst 1.0.0 kept the `Database` section in `plugins/Chatalyst/config.yml`. Now it lives in Kaku. You do not have to do anything, but this is what happens:

1. **The first time the new Kaku starts**, it copies the whole `Database` section of `plugins/Chatalyst/config.yml` into `plugins/Kaku/config.yml`. The console says:

   ```text
   Imported the Database section from plugins/Chatalyst/config.yml into plugins/Kaku/config.yml. Nothing was removed from plugins/Chatalyst; from now on the storage settings live in Kaku's file (/kaku reload).
   ```

   Kaku leaves a small file, `plugins/Kaku/.imported-from-chatalyst`, to remember it is done. The import happens once.
2. **Nothing is removed** from `plugins/Chatalyst/`, and **no data is moved**. The data stays where it was (see [where the data lives](#where-the-data-lives)).
3. **From then on the copy in Chatalyst's `config.yml` is ignored.** If it differs from Kaku's, Kaku warns you when it starts and on `/kaku reload`, and `/chatalyst reload` says the same to whoever ran it. Change the settings in Kaku's file. You can delete the old `Database` section from Chatalyst's file whenever you like; it does nothing.

If the import cannot finish, Kaku leaves `plugins/Kaku/.chatalyst-import-pending` and tries again on the next start.

### If you delete Kaku's config file

Do not delete `plugins/Kaku/config.yml`. If you do, Kaku looks at the copy in `plugins/Chatalyst/config.yml`:

- **It says MySQL or SQLite (`Enabled: true`).** Kaku does **not** start, because starting on empty YAML files would hide your real data. Restore `plugins/Kaku/config.yml` from your backup, or delete `plugins/Kaku/.imported-from-chatalyst` and restart to import the Chatalyst copy again.
- **It says YAML.** Kaku recreates the factory `config.yml` and writes a warning in the console. Nothing is lost, because YAML is what the factory file uses.

## When Kaku does not start

If Kaku cannot open the storage, it does not start, and **no plugin of the family starts** either, because they all need Kaku and its storage. Kaku writes a block like this in the console:

```text
Kaku did NOT start.
Kaku could not open its storage (MYSQL, data folder ...): ...
```

The reason follows, and the database password is never shown. The other plugins then say `Kaku is installed but did not start: see its own lines above.` and write nothing.

These are the usual causes:

| Cause | What to do |
| --- | --- |
| The MySQL server is down, or `Host`, `Port`, `User` or `Password` are wrong | Fix the database or the values in `plugins/Kaku/config.yml` and restart. |
| `plugins/Kaku/config.yml` has a YAML mistake | Fix the line, or delete the file to get the factory one back (read [the section above](#if-you-delete-kakus-config-file) first), and restart. |
| On the first import, `plugins/Chatalyst/config.yml` exists but cannot be read | Kaku will not guess where your data lives. Repair that file, or create `plugins/Kaku/config.yml` yourself with the right `Database` section, and restart. |

Nothing is written or changed while Kaku refuses to start. Fix the cause and restart.

## Other changes of backend

> [!WARNING]
> The import only goes from YAML to a database. Switching from SQLite to MySQL, or from a database back to YAML, does **not** copy your data. Back up the server first, or you start with empty or old player data on the new backend.

## Other files

| Folder | What is inside |
| --- | --- |
| The data folder (`Data_Folder`) | Player data when using YAML, the SQLite file `chatalyst.db` and `server-id.txt` |
| `plugins/Chatalyst/logs/` | Daily audit logs `chat-YYYY-MM-DD.log` (see [spy & logs](https://kazuo404.github.io/Chatalyst-source/chatalyst/en/spying.html#chat-logs)) |

## Limits

- The only built-in move is from YAML to SQLite or MySQL.
- A shared database without Redis shows changes from other servers after at most `Shared_Refresh_Seconds`, not instantly.
- Marriages, with their shared chest and shared balance, are kept per server: even on a shared database, a couple married on one server is not married on the others.