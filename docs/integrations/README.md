# Integrations Overview

SimplyMines can place custom blocks from any of the following texture/item plugins alongside vanilla Minecraft blocks, mixed in the same mine. Support for each is a soft-dependency — it's detected automatically at startup if the plugin is present.

* 🧱 [ItemsAdder](itemsadder.md) — custom blocks via the ItemsAdder API
* 🧱 [Nexo](nexo.md) — custom blocks, with optional no-physics placement
* 🧱 [CraftEngine](craftengine.md) — custom blocks, with optional no-physics placement

{% hint style="warning" %}
Detection happens once, on `onEnable`. If you install one of these plugins after SimplyMines has already started, restart the server (a `/reload` command is not sufficient) so SimplyMines can pick it up.
{% endhint %}

Custom blocks are configured per-mine in the block composition editor, alongside vanilla blocks — pick the block, set its weight/percentage, and (for supported integrations) whether it should skip physics updates on placement.
