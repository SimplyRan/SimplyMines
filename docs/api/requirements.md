# Requirements API

Requirements come in two flavors — see [Mine & Reset Requirements](../configuration/requirements.md) for the conceptual overview. Both are managed through `SimplyMinesAPI`.

## 🚫 Mine Requirements

Gate whether a player can break blocks in a mine.

```java
// Generic access
List<IMineRequirement> requirements = api.getMineRequirements("diamond");
IMineRequirement req = api.getMineRequirement("diamond", PermissionMineRequirement.class);

api.addMineRequirement("diamond", myCustomRequirement);
api.removeMineRequirement("diamond", myCustomRequirement);

// Convenience helpers — attach-or-update, enabled by default
api.setPermissionRequirement("diamond", "myserver.mines.diamond");
api.setEfficiencyRequirement("diamond", 3);   // requires Efficiency III+
```

***

## 🔄 Reset Requirements

Decide when a mine resets.

```java
List<IResetRequirement> requirements = api.getResetRequirements("diamond");
IResetRequirement req = api.getResetRequirement("diamond", TimeResetRequirement.class);

api.addResetRequirement("diamond", myCustomRequirement);
api.removeResetRequirement("diamond", myCustomRequirement);

// Convenience helpers — attach-or-update
api.setTimeResetRequirement("diamond", 600);        // reset every 10 minutes
api.setPercentResetRequirement("diamond", 20.0);    // reset once 20% is left (enabled by default)
```

***

## 🧩 Custom Requirements

You can register your own `IMineRequirement` / `IResetRequirement` implementations so SimplyMines can save and load them to/from a mine's JSON file, just like the built-in ones.

```java
public void onEnable() {
    SimplyMinesAPI api = SimplyMinesAPI.getInstance();

    api.registerMineRequirement(MyRequirement.NAME, MyRequirement::deserialize);
    api.registerResetRequirement(MyResetRequirement.NAME, MyResetRequirement::deserialize);
}
```

Requirements:

* Your class must implement `IMineRequirement` or `IResetRequirement`.
* It must expose a `public static final String NAME` field — this is the id used both when registering the factory and when persisting to JSON.
* Register your factory during `onEnable`, before mines are loaded from disk — declare SimplyMines as a hard `depend` (not `softdepend`) in your `plugin.yml` so load order is guaranteed, and register early in your `onEnable`.

{% hint style="danger" %}
If a mine's JSON file references a requirement id that no plugin has registered a factory for (e.g. your integration plugin isn't installed), that requirement is skipped when the mine loads.
{% endhint %}
