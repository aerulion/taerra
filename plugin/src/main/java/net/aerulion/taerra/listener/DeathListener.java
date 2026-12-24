package net.aerulion.taerra.listener;

import net.aerulion.taerra.bootstrap.MapServer;
import net.aerulion.taerra.platform.PaperWorlds;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.jetbrains.annotations.NotNull;

public record DeathListener(@NotNull MapServer map) implements Listener {

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onDeath(final @NotNull PlayerDeathEvent event) {
    this.map.died(PaperWorlds.player(event.getPlayer()));
  }
}
