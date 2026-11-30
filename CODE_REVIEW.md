# SimplyMines — Deep Code Review

**Reviewer role:** Principal Software Engineer / Security Specialist
**Scope:** Full plugin source, with emphasis on the new database layer (`database/`, `MineManager`, `MineSaver`, `RunnableManager`), GUI/command persistence paths, and gameplay listeners.
**Date:** 2026-07-24

---

## 1. Executive Summary

The codebase is well-organized for a Bukkit plugin of this size: clean package layout, a genuinely pluggable persistence layer behind `IDatabase` with proper dependency injection, registry-based extensibility for actions/requirements, and prepared statements throughout the SQL code. The two systemic risks are **thread safety** — mutable `BasicMine` state is serialized on async threads while the main thread mutates it, with no synchronization anywhere — and **unvalidated mine names flowing into file paths**, which is an arbitrary file write/delete primitive. Both are fixable with contained changes; nothing requires an architectural rewrite.

---

## 2. Critical Findings (Must-Fix)

> **Status update (2026-07-24):** C-1 through C-5 and S-1 through S-10 have
> all been fixed. Remaining open items: the minor nitpicks in section 4.

### C-1. ✅ FIXED — Path traversal via mine name → arbitrary file write/delete
**Files:** `database/impl/JsonDatabase.java` (saveMine ~line 92, deleteMine ~line 108), `commands/subcommands/CreateSubCommand.java:84`, `RenameSubCommand.java:69`

A mine name comes straight from command args and is used as a file name with zero validation. `/sm create ..\..\..\somefile` (or with `/`) escapes the `mines` folder:

```java
// JsonDatabase.saveMine — writes anywhere the server process can write
File mineFile = new File(minesFolder, mine.getName() + ".json");

// JsonDatabase.deleteMine — deletes any reachable *.json
Path path = Path.of(plugin.getDataFolder() + "/mines/" + mineName + ".json");
Files.deleteIfExists(path);
```

`simplymines.create` is typically a staff permission, but "staff can overwrite/delete arbitrary server files through a mine name" is still a real vulnerability (privilege escalation, accidents, and any future GUI/API that creates names). The same name also lands in the SQL `name` column (safe there — prepared statements) and in `simplymines.mine.<name>` permission nodes.

**Fix:** validate at creation/rename time *and* defend at the storage boundary:

```java
// Shared validator (e.g. in a NameValidator util); reject instead of sanitize.
private static final Pattern VALID_MINE_NAME = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

// CreateSubCommand / RenameSubCommand:
if (!VALID_MINE_NAME.matcher(mineName).matches()) {
    sender.sendMessage(...invalid-name message...);
    return;
}

// JsonDatabase (defense in depth — refuse to resolve outside the folder):
File mineFile = new File(minesFolder, mine.getName() + ".json");
if (!mineFile.toPath().normalize().startsWith(minesFolder.toPath().normalize())) {
    plugin.getLogger().severe("Refusing to save mine with unsafe name: " + mine.getName());
    return false;
}
```

Related: `database.sqlite.file` from config is also joined into a path unchecked (`SQLiteDatabase.buildHikariConfig`). Config is admin-controlled so it's lower severity, but the same `normalize().startsWith(...)` guard is cheap.

---

### C-2. ✅ FIXED — Unsynchronized cross-thread serialization of live `BasicMine` state → corrupted saves / `ConcurrentModificationException`
**Files:** `utils/MineSaver.java:17-20`, `database/MineSerializer.java` (`serialize`, ~lines 224-350), `objects/BasicMine.java` (all mutable collections)

`MineSaver.saveAsync` serializes the mine on an async thread. `MineSerializer.serialize` iterates the mine's **live** collections — `materials` (`HashMap`), `warnSeconds` (`ArrayList`), `blocksActions`, requirement lists — while the main thread freely mutates them (GUI toggles, `removeBlock`, `addAction`, `reset()`):

```java
// Async thread, iterating live main-thread state:
for (Map.Entry<String, Double> entry : mine.getMaterials()) { ... }   // live entrySet
for (Integer second : mine.getWarnSeconds()) { ... }                   // live list
for (Map.Entry<String, List<IAction>> entry : mine.getAllActions().entrySet()) { ... }
```

Consequences range from a `ConcurrentModificationException` that silently kills the save, to a torn snapshot written to disk. On top of that, **two writers can hit the same file concurrently**: an async `MineSaver` save and the main-thread periodic save in `RunnableManager.run()` both open a `FileWriter` on `<name>.json` with no coordination — interleaved writes produce unparseable JSON, which is permanent data loss for that mine at next load.

**Fix (snapshot-on-main-thread pattern):** do the *serialization* synchronously (it's pure in-memory work, cheap), and only the *I/O* asynchronously:

```java
// MineSaver
public static void saveAsync(SimplyMines plugin, MineManager mineManager, BasicMine mine) {
    // Snapshot on the main thread — no concurrent mutation possible.
    JsonObject snapshot = mineManager.serialize(mine);   // delegate to MineSerializer
    Bukkit.getScheduler().runTaskAsynchronously(plugin,
            () -> mineManager.saveSnapshot(mine.getName(), snapshot));
}
```

That requires splitting `IDatabase.saveMine(BasicMine)` into "serialize" (main thread) and "persist(name, json)" (any thread), and gives you a single choke point where per-mine write ordering can be enforced (e.g., a per-name `synchronized` block or a single-threaded save executor).

---

### C-3. ✅ FIXED — Blocking database I/O on the main server thread (tick freezes up to 30s with remote MySQL)
**Files:** `managers/RunnableManager.java:53-55, 62-67`, `managers/MineManager.java` (`deleteMine`, `loadMines`), `database/impl/SqlDatabase.java`

The periodic save loop and `saveAllMines` run on the main thread and now go through JDBC when MySQL/SQLite is selected. Two aggravating factors:

1. **HikariCP's default `connectionTimeout` is 30,000 ms.** A remote MySQL hiccup freezes the entire server for up to 30 seconds *per acquisition attempt*, inside the tick loop.
2. **SQLite runs with `maximumPoolSize(1)`** (correct for SQLite), which means a slow async GUI save *holds the only connection* while the main-thread periodic save blocks waiting for it.

`MineManager.deleteMine` (file/SQL delete) is also called synchronously from commands and from `BasicMine.setName`.

**Fix:**
- Move the periodic save and delete operations onto the async path (combined with the C-2 snapshot pattern, this is natural: snapshot all dirty mines on-tick, write off-thread).
- Configure sane pool timeouts in `SqlDatabase`:

```java
HikariConfig config = buildHikariConfig();
config.setConnectionTimeout(5_000);   // fail fast instead of stalling ticks
config.setInitializationFailTimeout(10_000);
this.dataSource = new HikariDataSource(config);
```
- Keep only the `onDisable` save synchronous (that's the one place blocking is correct).

---

### C-4. ✅ FIXED — Shutdown race: async saves can run after the connection pool is closed
**Files:** `SimplyMines.java` (`onDisable`, ~lines 128-137), `utils/MineSaver.java`, `managers/MineManager.java` (`closeDatabase`)

`onDisable` runs `saveAllMines()` then `mineManager.closeDatabase()`. Any `MineSaver.saveAsync` task still queued (e.g., a GUI was closed during shutdown) races with pool closure: it either throws `SQLException: pool is closed` (save silently lost) or — on modern Paper — the scheduler rejects async task registration during disable with an `IllegalPluginAccessException` from whatever triggered it.

**Fix:** track in-flight async saves and drain them before closing, or route all saves through a single-threaded `ExecutorService` owned by `MineManager` and shut it down cleanly:

```java
// MineManager
private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor();

public void closeDatabase() {
    saveExecutor.shutdown();
    try {
        saveExecutor.awaitTermination(10, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
    database.close();
}
```
A dedicated executor also fixes the Paper restriction on scheduling async tasks during `onDisable` and gives you the per-mine write ordering needed by C-2.

---

### C-5. ✅ FIXED — Rename flow deletes the old record *before* the new one is persisted
**File:** `objects/BasicMine.java:300-310`

```java
mineManager.deleteMine(name);        // old row/file gone NOW (sync)
this.name = newName;
mineManager.addMine(this);
MineSaver.saveAsync(plugin, mineManager, this);   // new record written LATER (async)
```

Between the synchronous delete and the async save there is a window (async thread backlog, save failure, crash) where the mine exists **only in memory**. If the async save fails (e.g., DB briefly unreachable — `saveMine` returns `false` but nobody checks), the mine is gone from storage entirely.

**Fix:** invert the order — write the new record first, delete the old one only on success:

```java
String oldName = this.name;
this.name = newName;
mineManager.addMine(this);
// off-thread: save new, then delete old only if save succeeded
if (mineManager.saveMine(this)) {
    mineManager.removeFromStorage(oldName);
}
mineManager.removeFromCache(oldName);
```
(The `boolean` return on `IDatabase.saveMine` exists precisely for this — use it.)

---

## 3. Recommended Improvements (Should-Fix)

### S-1. ✅ FIXED — `BlockBreakListener` ignores `mine.isEnabled()`
`onBlockBreak` runs requirements, cancels drops, and fires actions **even for disabled mines** — while `RunnableManager` correctly skips disabled mines for resets. A disabled mine still denying players or paying out economy actions is almost certainly unintended. Add `if (!mine.isEnabled()) continue;` at the top of the loop.

### S-2. ✅ FIXED — `CommandAction` resolves the target command too early (silent no-op)
`CommandAction.deserialize` calls `Bukkit.getCommandMap().getCommand(commandName)` at **load time**. If the target plugin loads after SimplyMines (or is loaded lazily), `command` is `null` forever and `perform()` silently returns. Resolve lazily at execution time and cache:

```java
if (command == null) {
    command = Bukkit.getCommandMap().getCommand(commandName);
    if (command == null) return; // still missing — consider logging once
}
```
Security note while you're there: with `as_console: true`, placeholder-expanded arguments run with console privilege. Placeholders are admin-configured so this is accepted risk, but it deserves a comment and a line in the docs.

### S-3. ✅ FIXED — Save failures are invisible / exceptions escape into scheduler tasks
- In `JsonDatabase.saveMine`, `serializer.serialize(mine)` runs *outside* the try/catch; `MineSerializer.getRequirementName` throws `RuntimeException` for a missing `NAME` field — that propagates as an ugly uncaught-exception stack in the async task and the save silently fails. Wrap the whole method body.
- Callers of `MineSaver.saveAsync` never learn about failures. At minimum, log at `WARNING` with the mine name in every failure path (SQL paths do this; the reflection path doesn't).
- Consider caching `getRequirementName` results in a `Map<Class<?>, String>` — reflection per requirement per save is wasted work.

### S-4. ✅ FIXED — `/sm reload` leaves open GUIs editing orphaned mine objects
`reloadMines()` clears the map and loads fresh instances, but any player with an editor GUI open still holds the **old** `BasicMine`. Closing that GUI triggers `MineSaver.saveAsync` on the stale object — resurrecting deleted state or overwriting the freshly loaded data. On reload, close relevant inventories first (iterate online players, `player.closeInventory()` when their open GUI belongs to the plugin).

### S-5. ✅ FIXED — `reset()` queues the entire region eagerly — O(volume) allocations
`BasicMine.reset()` allocates a `Location` + `PlaceableBlock` for every block position up front (a 200×100×200 mine = 4M objects queued at once) and `!force && !replaceMode` mode calls `loc.getBlock().isEmpty()` synchronously for the whole volume *during the reset call*, defeating the workload spreader for the scan phase. Consider a coordinate-iterating `Workload` that materializes `Location`s lazily inside `compute()`.

### S-6. ✅ FIXED — `CreateSubCommand` never persists the new mine
The mine is only written to storage when the editor GUI closes or the periodic save fires. A crash in between loses it. Add a `MineSaver.saveAsync(...)` right after `mineManager.addMine(basicMine)`.

### S-7. ✅ FIXED — MySQL hardening
- `allowPublicKeyRetrieval: true` as a shipped default combined with `useSSL: false` allows a MITM to request the password from the client. Fine on localhost; for the advertised *remote* use-case, document that `useSSL: true` should be enabled, and consider defaulting `allowPublicKeyRetrieval` to `false` unless SSL is off and host is loopback.
- The JDBC URL is built by string concatenation; a `database`/`host` value containing `?`, `&`, or `/` corrupts or injects URL parameters. Low risk (admin config), but a one-line character allowlist on host/database closes it.
- `MySQLDatabase.buildHikariConfig` creating a config section on the fly (`createSection`) mutates the in-memory config oddly; prefer just reading with defaults as `SQLiteDatabase` does.

### S-8. ✅ FIXED — Virtual call from base-class constructor
`SqlDatabase`'s constructor calls the abstract `buildHikariConfig()` before the subclass constructor body runs. It works today only because subclasses read the already-assigned `protected plugin` field and no subclass fields. This is a classic fragility trap (the earlier `MySQLDatabase` draft with a `config` field hit exactly this: the field was null during the super call). Prefer a `static` factory that builds the `HikariConfig` first and passes it to the base constructor.

### S-9. ✅ FIXED — `ChatInputManager` never cleans up on player quit
`PENDING` keeps the `UUID → Consumer` entry (which captures GUI/mine references) if a player disconnects mid-prompt. Tiny leak, but also a correctness quirk: the callback fires if they rejoin and chat. Register a `PlayerQuitEvent` handler that calls `ChatInputManager.cancel(player)`. Also note `AsyncPlayerChatEvent` is deprecated on Paper — migrate to `AsyncChatEvent` when convenient.

### S-10. ✅ FIXED — `MineManager.deleteMine` no longer deletes unloaded mines' storage
Since deletion now goes through `mines.remove(name)` + `database.deleteMine(name)` this is actually fine — but note the JSON backend can hold files for mines that *failed to load* (e.g., missing world). `reloadMines()` will resurrect them, and there's no way to delete them in-game because tab-complete and `getMine` only see loaded mines. Consider logging leftovers at load time.

---

## 4. Minor Nitpicks & Refinements

- **`Math.random()`** in `BasicMine.pickMaterial()` → prefer `ThreadLocalRandom.current().nextDouble()`; also the method is main-thread-only today, worth a comment since `Workload.compute()` proximity invites async reuse.
- **Typos:** `preform` → `perform` (SubCommand interface + all 13 implementations), `precent` → `percent` (`BasicMine.addBlock`), `max_milles_per_tick` (config key — can't rename without migration, but alias it), `createDefaultMin` → `createDefaultMine` (MineFactory), `fot the guide` comment in `WorkloadRunnable`.
- **`boolean mkdir = minesFolder.mkdirs();`** — assigning to a dead local to hush the lint warning appears twice in `JsonDatabase` and once in `SQLiteDatabase`; either check-and-log or annotate, don't fake-use.
- **`ConfigManager.applyValue`** does an unchecked cast; a wrong-typed config value (`save_mines_seconds: "abc"`) becomes a delayed `ClassCastException` far from the cause. Catch and fall back to the default with a warning naming the path.
- **Duplicated message `ConfigData` definitions** (`missing-mine-name`, `mine-not-found` re-declared in ~6 subcommands) — hoist shared ones into a `Messages` holder registered once.
- **`RunnableManager.saveAllMines`** updates `lastMineSaves` inside the per-mine loop; move it out (one assignment).
- **`GuiManager`** leaks `this` to every GUI constructor while its own fields are still null — safe now because GUIs only store the reference, but a comment (or lazy getters) would prevent a future ordering bug.
- **Unused field:** `RunnableManager.plugin` is no longer used after the DI refactor — remove it (and the constructor arg if you want to be strict).
- **Docs:** `IDatabase` deserves javadoc on threading expectations ("implementations must be safe to call from any thread" — or "main thread only", whichever you standardize on after C-2/C-3). `config.yml` should state that changing `database.type` requires a restart and that no automatic migration between backends occurs (worth offering a `/sm migrate <backend>` later).

---

## 5. Action Plan

1. **Validate mine names** (`^[A-Za-z0-9_-]{1,32}$`) at create/rename + path-containment guard in `JsonDatabase` (C-1). Smallest diff, biggest security payoff.
2. **Make serialization main-thread, I/O off-thread** via a snapshot split in `IDatabase`/`MineSaver`, with a single-threaded save executor owned by `MineManager` (fixes C-2 and C-4 together, and gives ordering guarantees).
3. **Get JDBC off the tick thread**: async periodic saves, `connectionTimeout(5s)`, keep only `onDisable` synchronous (C-3).
4. **Fix the rename ordering** to save-then-delete using `saveMine`'s boolean result (C-5).
5. Sweep the gameplay-correctness items: `isEnabled()` check in `BlockBreakListener`, lazy command resolution in `CommandAction`, save-on-create, and GUI invalidation on `/sm reload` (S-1, S-2, S-4, S-6).
