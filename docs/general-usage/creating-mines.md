# Creating & Managing Mines

## 🪓 1. Get the selection wand

The wand is a plain **Wooden Hoe**. Toggle it on with:

```
/sm tool
```

{% hint style="info" %}
You need `simplymines.tool` to toggle the wand, and `simplymines.select` to actually use it to mark corners.
{% endhint %}

***

## 📐 2. Select a region

With the wand in hand:

* **Left-click** a block to set Corner 1.
* **Right-click** a block to set Corner 2.

You'll get a chat confirmation for each corner.

***

## 🆕 3. Create the mine

```
/sm create <name>
```

Requires `simplymines.create`. This creates the mine using your current selection and immediately saves it to `plugins/SimplyMines/mines/<name>.json`.

***

## ✏️ 4. Edit the mine

Open the main GUI with `/sm`, or jump straight into a specific mine's editor with:

```
/sm edit <name>
```

From the editor GUI you can configure:

* 🧱 Block composition & percentages
* ⏱️ Reset interval / reset requirements
* ⚠️ Warning intervals & messages
* 💥 Physics toggle
* 📍 Teleport location
* 🧩 Mine & reset requirements (permission, tool efficiency, percentage-mined)

***

## 🧰 Other management commands

| Action | Command |
| --- | --- |
| Move a mine to your current selection | `/sm reassign <name>` |
| Rename a mine | `/sm rename <old> <new>` |
| Force a reset right now | `/sm reset <name>` |
| Force-save to disk | `/sm save <name>` |
| Set the reset teleport point to your location | `/sm setteleport <name>` |
| Teleport to a mine | `/sm teleport <name>` |
| Disable/enable the auto-reset timer | `/sm disable <name>` / `/sm enable <name>` |
| Delete a mine permanently | `/sm delete <name>` |
| Reload config + mines from disk | `/sm reload` |

{% hint style="danger" %}
`/sm delete <name>` removes the mine's JSON file from disk immediately — there's no confirmation prompt or undo.
{% endhint %}

See the full [Commands](commands.md) and [Permissions](permissions.md) reference for details.
