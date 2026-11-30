# Developer API Overview

SimplyMines exposes a Java API (added in **1.1.0**) via `me.simplyran.simplymines.api.SimplyMinesAPI`, plus the custom `BlockBrokenInMineEvent`.

## 📦 Adding SimplyMines as a dependency

Add SimplyMines as a `compileOnly` dependency in your build, and depend on it in your `plugin.yml`:

{% code title="build.gradle" %}
```groovy
dependencies {
    compileOnly files("libs/SimplyMines-1.1.0.jar")
}
```
{% endcode %}

{% code title="plugin.yml" %}
```yaml
depend: [SimplyMines]      # or softdepend, if the integration is optional
```
{% endcode %}

{% hint style="warning" %}
SimplyMines is not currently published to a public Maven repository — build against the plugin jar directly, or ask on the plugin's support channel about a repository.
{% endhint %}

***

## 🔑 Getting the API instance

`SimplyMinesAPI` registers itself as a singleton when SimplyMines enables:

```java
SimplyMinesAPI api = SimplyMinesAPI.getInstance();
```

{% hint style="info" %}
Make sure your plugin's `onEnable` runs after SimplyMines has enabled — use `depend`/`softdepend` in `plugin.yml`, and Bukkit will guarantee load order for you.
{% endhint %}

***

## 🧭 What you can do

* ⛏️ [Mines API](mines.md) — read, create, and delete mines; read a player's wand selection.
* 🧩 [Requirements API](requirements.md) — attach/read/update mine and reset requirements, including registering your own custom requirement types.
* 📡 [Events](events.md) — listen for `BlockBrokenInMineEvent`.

***

## 🧪 A minimal example

```java
public class MyIntegration {

    public void onExampleUsage() {
        SimplyMinesAPI api = SimplyMinesAPI.getInstance();

        BasicMine mine = api.getMine("diamond");
        if (mine != null) {
            api.setTimeResetRequirement("diamond", 600);       // reset every 10 minutes
            api.setPercentResetRequirement("diamond", 20.0);   // ...or once 20% is left
            api.setPermissionRequirement("diamond", "myserver.mines.diamond");
        }
    }
}
```
