# Mine & Reset Requirements

SimplyMines splits "can this player mine here?" and "should this mine reset now?" into two separate, extensible requirement systems.\
Both are configurable in-game through the mine editor GUI, and both are extensible from the [Developer API](../api/requirements.md).

## 🚫 Mine Requirements

Mine requirements decide whether a **player is allowed to break a block** inside a mine. A mine can have multiple requirements attached; all enabled ones must be satisfied.

### 🔐 Permission

`permission_mine_requirement`

Player must have a specific permission node (configured per-mine).

**Deny message:** `messages.no-permission-mine`

### ⛏️ Tool Efficiency

`efficiency_mine_requirement`

Player's held tool must have at least the configured Efficiency enchantment level.

**Deny message:** `messages.higher-efficiency-level`

### 📖 Tool Enchantments

`enchantment_mine_requirement`

Player's held tool must have **every** listed enchantment at the listed level or higher, e.g. Fortune III + Unbreaking III + Efficiency III. Enchantments are added and adjusted in the GUI (`Mine Requirements` → `Add Requirement` → `Min Enchantments`).

**Deny message:** `messages.missing-enchantments` (placeholder `<enchantments>`)

### 🧪 Tool Attributes

`attribute_mine_requirement`

Player's held tool must reach a **minimum value** for every listed attribute. An entry is one of:

* **Vanilla item attribute** (e.g. `minecraft:attack_damage`, `minecraft:mining_efficiency`) — the total of the tool's own modifiers for the main hand.
* **Custom attribute** — a number another plugin stores on the tool (its persistent data), written as `namespace:key`, e.g. `myplugin:pickaxe_speed`. Integer, decimal and numeric-text values are all read as numbers. A tool without the value counts as `0`.

In the GUI (`Mine Requirements` → `Add Requirement` → `Min Attributes`) you can pick a vanilla attribute from the list, type a custom key, or hold a tool and click **Detect From Held Tool** to add every custom value on it. Minimums support whole and fine steps (0.1, 0.25, 0.5) or an exact typed value, and the edit menu shows what your held tool currently has.

**Deny message:** `messages.missing-attributes` (placeholder `<attributes>`)

{% hint style="info" %}
Each requirement can be individually enabled/disabled without removing its configuration.
{% endhint %}

***

## 🔄 Reset Requirements

Reset requirements decide **when a mine resets**. A mine can combine multiple reset requirements — for example, reset on a fixed interval, but also early once mostly mined out.

### ⏱️ Time

`time_reset_requirement`

Resets once `reset_time` seconds have elapsed since the last reset. Always enabled — this is the mine's main reset timer.

### 📉 Percentage Mined

`percent_reset_requirement`

Resets once the percentage of the mine left unmined drops to/below a configured threshold, regardless of the timer. Can be toggled on/off.

{% hint style="success" %}
If a mine has both enabled, it resets on whichever condition is met first.
{% endhint %}

***

## ⚙️ Configuring requirements

The easiest way is through the in-game GUI: `/sm edit <name>` → mine/reset requirement menus.\
Requirements can also be read, added, or updated via the [Developer API](../api/requirements.md), and third-party plugins can register entirely new requirement types (see [Custom Requirements](../api/requirements.md#custom-requirements)).
