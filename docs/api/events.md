# Events

## 📡 BlockBrokenInMineEvent

Fired whenever a player breaks a block that's inside a mine's region and passes that mine's requirements.

```java
package me.simplyran.simplymines.events;

public class BlockBrokenInMineEvent extends Event {
    BasicMine getMine();
    Player getPlayer();
    Block getBlock();
}
```

### 🧪 Example listener

```java
public class MyListener implements Listener {

    @EventHandler
    public void onMineBlockBreak(BlockBrokenInMineEvent event) {
        BasicMine mine = event.getMine();
        Player player = event.getPlayer();
        Block block = event.getBlock();

        // e.g. award custom currency per block broken in a specific mine
        if (mine.getName().equalsIgnoreCase("diamond")) {
            economy.deposit(player, 5.0);
        }
    }
}
```

Register it the normal Bukkit way:

```java
getServer().getPluginManager().registerEvents(new MyListener(), this);
```

{% hint style="danger" %}
This event is **not cancellable** — it fires after the block break (and the mine's own bookkeeping, like the blocks-broken counter) has already happened. If you need to prevent the break itself, use a standard `BlockBreakEvent` listener with a priority earlier than `MONITOR` instead, and check `mine.isInsideMine(block.getLocation())`.
{% endhint %}
