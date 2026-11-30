# Mines API

All of these live on `SimplyMinesAPI` (`SimplyMinesAPI.getInstance()`).

## 🔍 Reading mines

```java
BasicMine mine = api.getMine("diamond");        // null if it doesn't exist (exact name match)
Collection<BasicMine> allMines = api.getMines();
```

`BasicMine` exposes (among others):

| Method | Description |
| :--- | :--- |
| `isInsideMine(Location)` | Whether a location falls inside the mine's region. |
| `getPercentageOfMineLeft()` | Percentage of the mine still unmined. |
| `getMainMaterial()` | The highest-weighted block in the composition. |
| `getPercentage(String block)` / `setPercentage(String block, double percent)` | Read/set a block's weight in the composition. |
| `getTotalPercentage()` | Sum of all configured block percentages. |
| `getMaterials()` | The full block-composition map. |
| `addBlockBroken()` | Increments the mine's "blocks broken since last reset" counter. |
| `reset()` | Triggers an immediate reset of the mine. |
| `isEnabled()` | Whether the mine's auto-reset timer is enabled. |

***

## 🆕 Creating and deleting mines

```java
BasicMine mine = new BasicMine(/* ... */);
api.addMine(mine);       // registers it in-memory only — persisted on the next scheduled save
```

```java
api.deleteMine("diamond");   // removes it from memory AND deletes mines/diamond.json from disk
```

{% hint style="warning" %}
`addMine` does **not** save to disk immediately — it's picked up by the next periodic save (`save_mines_seconds` in `config.yml`), or you can force it with `/sm save <name>` in-game.
{% endhint %}

***

## 📐 Reading a player's wand selection

```java
Pair<Location, Location> corners = api.getPlayerSelection(player.getUniqueId());
if (corners != null && corners.first() != null && corners.second() != null) {
    // both corners have been selected
}
```

{% hint style="info" %}
This mirrors what `/sm create` and `/sm reassign` use internally — `first()`/`second()` may be `null` individually if the player has only selected one corner so far, or the whole `Pair` may be `null` if they haven't selected anything.
{% endhint %}
