package net.aerulion.taerra.listener;

import net.aerulion.taerra.chat.MapHint;
import net.aerulion.taerra.platform.PaperWorlds;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class JoinHint implements Listener {

  private final @NotNull Plugin plugin;
  private final @NotNull MapHint hint;
  private final @NotNull NamespacedKey lastShown;

  public JoinHint(final @NotNull Plugin plugin, final @NotNull MapHint hint) {
    super();
    this.plugin = plugin;
    this.hint = hint;
    this.lastShown = new NamespacedKey(plugin, "join_hint");
  }

  @EventHandler
  public void onJoin(final @NotNull PlayerJoinEvent event) {
    final @NotNull Player player = event.getPlayer();
    player.getScheduler().runDelayed(this.plugin, _ -> show(player), null, MapHint.DELAY_TICKS);
  }

  private void show(final @NotNull Player player) {
    final @NotNull PersistentDataContainer data = player.getPersistentDataContainer();
    if (this.hint.show(
        PaperWorlds.player(player),
        data.getOrDefault(this.lastShown, PersistentDataType.LONG, 0L))) {
      data.set(this.lastShown, PersistentDataType.LONG, System.currentTimeMillis());
    }
  }
}
