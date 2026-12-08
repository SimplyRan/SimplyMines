# Permissions

## 🔐 Command permissions

| Permission | Grants |
| :--- | :--- |
| `simplymines.admin` | Open the main GUI (`/sm`) and the per-mine editor (`/sm edit`). |
| `simplymines.tool` | Toggle the selection wand on/off (`/sm tool`). |
| `simplymines.select` | Use the wand to actually mark corners once it's toggled on. |
| `simplymines.create` | Create new mines (`/sm create`). |
| `simplymines.reset` | Force-reset a mine (`/sm reset`). |
| `simplymines.move` | Move/reassign a mine's region (`/sm reassign`). |
| `simplymines.rename` | Rename a mine (`/sm rename`). |
| `simplymines.save` | Force-save a mine to disk (`/sm save`). |
| `simplymines.setteleport` | Set a mine's teleport point (`/sm setteleport`). |
| `simplymines.teleport` | Base permission required to use `/sm teleport` at all. |
| `simplymines.teleport.<mine>` | Per-mine permission required in addition to the base one — see below. |
| `simplymines.disable` | Disable a mine's auto-reset timer (`/sm disable`). |
| `simplymines.enable` | Re-enable a mine's auto-reset timer (`/sm enable`). |
| `simplymines.delete` | Permanently delete a mine (`/sm delete`). |
| `simplymines.reload` | Reload config/mines (`/sm reload`). |
| `simplymines.gui` | Switch your own menus between Canvas and classic (`/sm gui`). Everyone by default. |

***

## ⛏️ Mining perk permissions

These decide which **players** get a mine's Auto Pickup / Auto Smelt perks. The perk must also be switched on for the mine itself (Mine Settings in `/sm edit <name>`). Without the permission the player mines normally.

| Permission | Grants |
| :--- | :--- |
| `sm.use.autopickup` | Drops go straight into the inventory in mines with **Auto Pickup** enabled. |
| `sm.use.autosmelt` | Drops are smelted (ores → ingots, etc.) in mines with **Auto Smelt** enabled. |

{% hint style="info" %}
`sm.use.autopickup` defaults to **everyone**, so existing Auto Pickup mines keep working; negate it for groups that should not have it. `sm.use.autosmelt` defaults to **operators only**, so grant it to the groups that should get smelting.

Cobblestone, cobbled deepslate and stone are never smelted by default. Edit `auto-smelt.excluded-materials` in `config.yml` to add or remove materials (exact material names, matched against the item being smelted).
{% endhint %}

***

## 🚀 Per-mine teleport permission

`/sm teleport <name>` checks `simplymines.teleport.<name>` on top of the base `simplymines.teleport` permission.\
This lets you grant a group access to teleport to specific mines only:

{% code title="permissions config example" %}
```yaml
groups:
  vip:
    permissions:
      - simplymines.teleport
      - simplymines.teleport.diamond
      - simplymines.teleport.emerald
```
{% endcode %}

{% hint style="warning" %}
A player without `simplymines.teleport.<name>` for a given mine is denied even if they have the base `simplymines.teleport` permission.
{% endhint %}

***

## 🧩 Mine requirement permissions (set per-mine by admins)

Separately from the command permissions above, admins can attach a **permission mine requirement** to any mine through the GUI or [API](../api/requirements.md) — this gates whether a _player can break blocks in that mine at all_.

{% hint style="info" %}
The permission node itself is arbitrary and chosen by whoever configures the mine (e.g. `simplymines.mine.diamond`) — it isn't hardcoded.\
Check each mine's configuration, or ask your admin, for the exact node required to mine there.
{% endhint %}

If a player fails a mine requirement, they'll see the configured deny message instead of being able to break the block:

| Requirement | Deny message key |
| :--- | :--- |
| Permission | `messages.no-permission-mine` |
| Tool Efficiency | `messages.higher-efficiency-level` |
| Tool Enchantments | `messages.missing-enchantments` |
| Tool Attributes | `messages.missing-attributes` |
