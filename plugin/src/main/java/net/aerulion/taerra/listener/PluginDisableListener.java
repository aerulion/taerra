package net.aerulion.taerra.listener;

import net.aerulion.taerra.bootstrap.MapServer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.jetbrains.annotations.NotNull;

public record PluginDisableListener(@NotNull MapServer map) implements Listener {

  @EventHandler
  public void onPluginDisable(final @NotNull PluginDisableEvent event) {
    this.map.forget(event.getPlugin().getName());
  }
}
