# SimplyMines — Architecture Review

> Reviewed against: branch `dev`  
> Scope: all Java sources under `src/main/java`

---

## Summary

The plugin is well-structured for its size and shows clear design intent (workload splitting, registry patterns, async saves, strategy interfaces). The critical issues below are things that will either cause bugs in production or make the codebase significantly harder to grow.

Severity scale used throughout this document:
- 🔴 **[blocking]** — correctness bug or serious design flaw; fix before next release
- 🟡 **[important]** — not a crash today, but a real trap or maintainability problem
- 🟢 **[nit]** — minor cleanup, naming, or consistency issue

---

## 🔴 Critical / Correctness

### 1. Default values are split between two classes and contradict each other

**Files:** `MineSerializer.java:38–42` and `MineFactory.java:14–21`

Both classes define the same default flags, but with different values:

| Flag | `MineSerializer` | `MineFactory` |
|------|-----------------|---------------|
| `DEFAULT_WARN_NEAR` | `true` | `false` |
| `DEFAULT_WARN_DISTANCE` | `50` | `1` |
| `DEFAULT_TELEPORT_PLAYERS` | `true` | `false` |

A mine created via `/sm create` gets `MineFactory` defaults. That same mine, after being saved and reloaded (it won't have `warnNear` in JSON yet because it was never set), gets the *serializer* defaults on reload. The mine silently changes behaviour across restarts.

**Fix:** Put all defaults in one place (`BasicMine` or a `MineDefaults` constants class) and reference that single source from both `MineFactory` and `MineSerializer`.

---

### 2. `fortuneEnabled` field is dead weight — never persisted or initialised

**File:** `BasicMine.java:53`

```java
@Getter @Setter private boolean fortuneEnabled;
```

The field is declared but:
- never set in the constructor (always `false`)
- never read anywhere in the codebase
- never serialized/deserialized

If this feature is intended, it needs to be wired up. If not, remove the field so it doesn't mislead future contributors.

---

### 3. `BlockBreakListener`: unknown subcommand shown instead of "no permission"

**File:** `MainCommand.java:73–88`

When a subcommand name matches but the sender lacks permission, the loop body's `if` is false so it moves to the next subcommand. `foundCmd` stays `false`, so after the loop the player sees `"Unknown subcommand: <name>"` instead of `"No permission"`. This leaks command existence to unauthorised players and shows a confusing error.

**Fix:**

```java
for (SubCommand subCommand : subCommands) {
    if (!subCommand.getName().equals(subCommandName)) continue;
    // command exists
    if (!sender.hasPermission(subCommand.getPermission())) {
        sender.sendMessage(MessageUtils.format(sender, noPermission));
        return true;
    }
    // ...run command
    foundCmd = true;
    break;
}
```

---

### 4. `RegionResetWorkload` allocates a new `Location` per block

**File:** `RegionResetWorkload.java:47–48`

```java
Location location = new Location(world, x, y, z);
```

`compute()` is called **once per block position**, one tick at a time. A 50×50×20 mine is 50,000 calls. Each call allocates a `Location` object and immediately discards it. On large servers this creates measurable GC pressure.

**Fix:** Cache a single `Location` and mutate it on each call (Bukkit `Location` is mutable):

```java
private final Location reusable;

// constructor:
this.reusable = new Location(world, minX, minY, minZ);

// compute():
reusable.setX(x); reusable.setY(y); reusable.setZ(z);
if (!onlyReplaceAir || reusable.getBlock().isEmpty()) {
    blockPicker.get().place(reusable);
}
```

---

### 5. `EconomyAction.perform` throws `RuntimeException` on block break

**File:** `EconomyAction.java:38–46`

```java
if (economy == null) {
    throw new RuntimeException("Cannot use Economy Action, vault is not installed!");
}
```

This exception propagates up through `BlockBreakListener.onBlockBreak`, is caught by Bukkit's event system, and prints a full stack trace to the server console **for every block the player breaks** inside a mine. It will also potentially disrupt the event chain.

**Fix:** Check for `null` economy at registration time (refuse to register `EconomyAction` if Vault isn't loaded), or log a warning and skip gracefully in `perform` instead of throwing.

---

## 🟡 Important Architecture Issues

### 6. `BasicMine` is a God Object with 14-parameter constructor

**File:** `BasicMine.java:59–108`

The class owns: materials, block cache, region, reset counters, warn state, physics flag, actions, requirements, replace mode, fortune flag, auto-pickup. Its constructor takes 14 arguments. This means:

- Every new mine setting means changing the constructor signature in 3 places (constructor, `MineFactory`, `MineSerializer.deserialize`)
- It is impossible to test in isolation
- Mixing configuration state (flags) with runtime state (`blocksBroken`, `warnedSeconds`) makes serialization brittle

**Recommended direction:** Extract a `MineSettings` value object that holds all the boolean flags and config values (this file already exists at `settings/MineSettings.java` but isn't used by `BasicMine`). `BasicMine` then takes `MineSettings` plus its runtime dependencies.

---

### 7. Static registries make testing impossible and hide dependencies

**Files:** `ActionRegistry.java`, `MineRequirementRegistry.java`, `ResetRequirementRegistry.java`

All three are pure-static classes with static `HashMap`s. This means:

- State leaks between tests (no way to clear between runs)
- No way to inject a mock registry
- Registration order in `SimplyMines.onEnable` is a global side effect

**Fix:** Make the registries instance classes injected as dependencies. The `SimplyMinesAPI` already accepts injected managers — apply the same pattern to registries.

---

### 8. `WarnUtils` is hard-wired to `TimeResetRequirement`

**File:** `WarnUtils.java:28`

```java
TimeResetRequirement timeReq = mine.getResetRequirement(TimeResetRequirement.class);
if (timeReq == null) return;
```

Warnings only fire for time-based resets. If someone adds a custom `IResetRequirement`, warnings will silently never fire for that mine. The warning countdown concept is specific to time-based resets, but this coupling should be explicit in the design, not accidental.

**Options:**
1. Extend `IResetRequirement` with an optional `getSecondsUntilReset()` method (returning `-1` if not applicable) so any requirement can participate in warnings.
2. Document clearly that the warn system is time-only and won't work with custom requirements.

---

### 9. `BasicMine.reset()` duplicates block-cache building from the constructor

**File:** `BasicMine.java:166–174` (mirrors constructor `BasicMine.java:97–105`)

The identical loop appears in both places:

```java
for (String blockName : materials.keySet()){
    IBlock block = ItemUtils.getCustomBlock(blockName);
    if (!usePhysics){ block = ItemUtils.getNoPhysicsBlock(block); }
    blockCache.put(blockName, block);
}
```

This violates DRY and means future changes to block-resolution logic must be made in two places.

**Fix:** Extract a private `rebuildBlockCache()` method and call it from both sites.

---

### 10. `GuiManager` eagerly constructs all 22 GUIs at startup

**File:** `GuiManager.java:38–62`

All GUI objects are created at plugin start even if the server runs headlessly or the admin never opens a single GUI. Each GUI object likely registers listeners or holds state.

**Fix:** Lazy-initialise each GUI on first access, or use a simple factory map `Map<Class<? extends BaseGui>, Supplier<BaseGui>>`.

---

### 11. `O(n)` mine scan on every block-break event

**File:** `BlockBreakListener.java:38`

```java
for (BasicMine mine : mineManager.getMines()){
```

Every block break anywhere in the world scans all mines linearly. On a busy server with many mines and many players, this multiplies quickly.

**Fix:** Maintain a spatial index (even a simple per-world `Map<ChunkCoord, List<BasicMine>>`) so only mines in the relevant chunk are checked. The `BoxedRegion` class already knows its bounds, making this straightforward.

---

### 12. `SimplyMinesAPI` imports concrete requirement implementations

**File:** `SimplyMinesAPI.java:15–17`

The public API class directly imports and instantiates `EfficiencyMineRequirement`, `PermissionMineRequirement`, `TimeResetRequirement`, `PercentResetRequirement`. Third-party plugins that depend on the API are now coupled to internal implementation classes.

**Fix:** Move the convenience factory methods (`setEfficiencyRequirement`, `setTimeResetRequirement`, etc.) to their own `MineRequirements` utility class, or keep them in the API but accept parameters only — let the API create the objects internally without exposing the concrete types.

---

### 13. `MineSerializer` uses reflection to read `NAME` fields

**File:** `MineSerializer.java:359–370`

```java
Field field = clazz.getField("NAME");
return (String) field.get(null);
```

This is fragile (throws `RuntimeException` if the field is missing), bypasses the compiler, and surprises contributors implementing custom requirements. The intent is to get the serialisation key from each requirement type.

**Fix:** Add a default method to `IResetRequirement` and `IMineRequirement`:

```java
default String getSerializationKey() {
    // default: read from NAME field as before
}
// OR: make it abstract so implementors must provide it explicitly
String getSerializationKey();
```

---

### 14. `BlockBreakListener` fires and listens to `BlockBrokenInMineEvent` in the same class

**File:** `BlockBreakListener.java:57–71`

The listener fires `BlockBrokenInMineEvent` at line 57 and then catches it at line 70 in the same class. This works, but it means:
- `addBlockBroken()` is always called regardless of whether other plugins cancel the custom event
- The ordering between the fire and the handler is implicit and surprising

**Fix:** Call `mine.addBlockBroken()` directly inside `onBlockBreak` after firing the event (and check if it was cancelled). The custom event is useful for other plugins — it doesn't need a handler in this same class.

---

## 🟢 Minor / Nits

### 15. Typo: `addBlock` parameter is named `precent` instead of `percent`

**File:** `BasicMine.java:270`

```java
public void addBlock(@NotNull String block, double precent){
```

---

### 16. `ActionRegistry` internal map is named `REQUIREMENTS`

**File:** `ActionRegistry.java:9`

```java
private static final Map<String, ActionFactory> REQUIREMENTS = new HashMap<>();
```

Should be `ACTIONS` to match the class purpose. Same pattern exists in `MineRequirementRegistry` (correctly named `REQUIREMENTS`), but `ActionRegistry` copied the name without changing it.

---

### 17. `MineManager.getMinesNames()` manually builds a list that's already the map's key set

**File:** `MineManager.java:122–128`

```java
public List<String> getMinesNames(){
    List<String> minesName = new ArrayList<>();
    for (BasicMine mine : getMines()){
        minesName.add(mine.getName());
    }
    return minesName;
}
```

Since mines are stored as `HashMap<String, BasicMine>` (keyed by name), this is just:

```java
public Set<String> getMinesNames() {
    return Collections.unmodifiableSet(mines.keySet());
}
```

---

### 18. `JsonDatabase.loadMines()` creates a redundant local `Gson` instance

**File:** `JsonDatabase.java:58`

```java
Gson gson = new Gson();  // local, no pretty-printing
```

A class-level `private static final Gson GSON` (with pretty-printing) is already declared at line 29. The local variable should be removed and the class-level constant used instead.

---

### 19. `boolean mkdir` result is ignored in two places in `JsonDatabase`

**File:** `JsonDatabase.java:48`, `JsonDatabase.java:93`

```java
boolean mkdir = minesFolder.mkdirs();
```

The result of `mkdirs()` is assigned but never checked. If the directory cannot be created (permissions, disk full), the subsequent file I/O will fail silently with a confusing error.

**Fix:** `if (!minesFolder.mkdirs()) { plugin.getLogger().severe("..."); return; }`

---

### 20. `SimplyMinesAPI` singleton allows silent replacement

**File:** `SimplyMinesAPI.java:43–45`

```java
if (INSTANCE == null){
    INSTANCE = this;
}
```

If `SimplyMinesAPI` is constructed twice (e.g., after a reload), the second instance is silently dropped but is the one actually wired to the new managers. Other plugins holding `SimplyMinesAPI.getInstance()` would talk to stale managers.

**Fix:** Either always replace `INSTANCE` unconditionally, or throw if it's already set (and clear it in `onDisable`).

---

## Positive Notes

- The workload-distribution pattern (`WorkloadRunnable` / `RegionResetWorkload`) is a great approach for spreading heavy region resets across ticks — the only issue is the per-block allocation noted above.
- The async save executor with ordered per-mine writes (`saveExecutor`) is correct and avoids the common bug of racing saves.
- Path-traversal defence in `JsonDatabase.resolveMineFile` is a good security measure.
- `MineSerializer` being shared across all database backends is the right call — the on-disk format is identical regardless of storage engine.
- `BoxedRegion` pre-computes bounds in the constructor — avoids repeated `Math.min/max` on every containment check.
- `shutdown()` draining async writes before synchronous final saves is correct shutdown hygiene.
