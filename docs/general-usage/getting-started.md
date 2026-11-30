# Getting Started

## 📋 Requirements

* Paper (or a Paper fork) **1.21.4 – 26.x**
* Java 21

***

## 🧩 Optional soft-dependencies

SimplyMines detects these automatically if installed — **none are required**:

{% tabs %}
{% tab title="PlaceholderAPI" %}
Enables all `%simplymines_...%` placeholders.

[Download PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)
{% endtab %}

{% tab title="ItemsAdder" %}
Enables custom block support in mine compositions.

[Download ItemsAdder](https://www.spigotmc.org/resources/itemsadder.73355/)
{% endtab %}

{% tab title="Nexo" %}
Enables custom block support in mine compositions.

[Download Nexo](https://modrinth.com/plugin/nexo)
{% endtab %}

{% tab title="CraftEngine" %}
Enables custom block support in mine compositions.

[Download CraftEngine](https://modrinth.com/plugin/craftengine)
{% endtab %}
{% endtabs %}

***

## 📦 Installation

1. Drop the `SimplyMines-<version>.jar` into your server's `plugins/` folder.
2. Start (or restart) the server. SimplyMines will generate its default `config.yml` under `plugins/SimplyMines/`.
3. _(Optional)_ Install any of the soft-dependencies above **before** starting the server so SimplyMines detects them on load.
4. Give yourself the `simplymines.admin` permission (or set it in your permissions plugin) so you can open the GUI with `/sm`.

{% hint style="warning" %}
Texture-manager plugins (ItemsAdder / Nexo / CraftEngine) are only detected once, on `onEnable`.\
If you install one **after** SimplyMines has already started, a plain `/reload` isn't enough — fully restart the server.
{% endhint %}

***

## ✅ Verifying it works

Run `/sm` in-game. If you have `simplymines.admin`, the Mine Browser GUI should open — that confirms the plugin loaded correctly.

{% hint style="success" %}
Ready to build your first mine? Continue to [Creating & Managing Mines](creating-mines.md).
{% endhint %}
