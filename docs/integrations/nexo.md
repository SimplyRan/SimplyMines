# Nexo

SimplyMines can place [Nexo](https://modrinth.com/plugin/nexo) custom blocks as part of a mine's composition.

## ⚙️ Setup

1. Install Nexo and make sure your custom blocks are registered.
2. Start SimplyMines **after** Nexo (normal plugin load order is fine).
3. In the mine's block editor, add a block entry using the Nexo block ID instead of a vanilla `Material`.

***

## 🔧 How it works

Blocks are placed via Nexo's `NexoBlocks.blockData(id)` API, applying the resulting `BlockData` to the location.

{% hint style="warning" %}
If the ID doesn't resolve, that placement is silently skipped for that tick.
{% endhint %}

***

## 💥 Physics

{% hint style="success" %}
Nexo blocks support a "no physics" placement mode (`applyPhysics = false`) — enable this per-block in the mine editor to skip physics updates when the block is placed during a reset, which is generally faster and avoids unwanted physics chain reactions (e.g. falling sand, water flow) mid-reset.
{% endhint %}
