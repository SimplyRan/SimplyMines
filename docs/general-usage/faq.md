# FAQ

## 🗄️ Storage & Setup

### Where are mines stored?

Each mine is its own JSON file at `plugins/SimplyMines/mines/<name>.json`.

### Do I need PlaceholderAPI / ItemsAdder / Nexo / CraftEngine?

No — all four are optional soft-dependencies. SimplyMines works fine without any of them; features tied to them (placeholders, custom blocks) simply won't be available. See [Getting Started](getting-started.md).

***

## 🔄 Resets & Performance

### My mine isn't resetting.

Check that it's enabled (`/sm enable <name>`) and that at least one reset requirement (time and/or percentage) is configured for it via `/sm edit <name>`. See [Mine & Reset Requirements](../configuration/requirements.md).

### Resets are causing lag.

Lower `max_milles_per_tick` in `config.yml` to give the Workload System a smaller per-tick budget. This slows down how fast a reset finishes but reduces its impact on tick time. See [Configuration](../configuration/README.md).

***

## 🔐 Permissions & Access

### How do I restrict who can mine in a specific mine?

Attach a permission or tool-efficiency mine requirement to it via the editor GUI, or the [Requirements API](../api/requirements.md) if you're integrating from another plugin.

### How do I let a specific group teleport to only some mines?

Grant them the base `simplymines.teleport` permission plus `simplymines.teleport.<mine>` for each mine they should be able to reach — see [Permissions](permissions.md).

***

## 👨‍💻 Developer Questions

### Can other plugins hook into SimplyMines?

Yes — see the [Developer API](../api/README.md) for reading/creating mines, managing requirements, registering custom requirement types, and listening for `BlockBrokenInMineEvent`.
