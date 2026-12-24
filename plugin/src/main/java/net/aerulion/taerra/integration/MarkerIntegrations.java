package net.aerulion.taerra.integration;

import java.util.Collection;
import java.util.List;
import net.aerulion.taerra.api.marker.MarkerRegistry;
import net.aerulion.taerra.config.LiveSettings;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.platform.Platform;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record MarkerIntegrations(
    @NotNull Plugin plugin, @NotNull MarkerRegistry markers, @NotNull TaerraConfig config)
    implements LiveSettings.Integrations {

  @Override
  public Platform.@Nullable Task start(
      final LiveSettings.@NotNull Layer layer, final boolean shown) {
    final @Nullable BukkitTask task =
        switch (layer) {
          case WORLDGUARD ->
              hooked("WorldGuard", "regions show")
                  ? WorldGuardRegions.start(this.plugin, this.markers, this.config, shown)
                  : null;
          case TOWNY ->
              hooked("Towny", "towns show")
                  ? TownyTowns.start(
                      this.plugin,
                      this.markers,
                      this.config,
                      shown,
                      this.config
                          .platform()
                          .config()
                          .getBoolean("markers.towny.private-spawns", false))
                  : null;
          case GRIEFPREVENTION ->
              hooked("GriefPrevention", "claims show")
                  ? GriefPreventionClaims.start(this.plugin, this.markers, this.config, shown)
                  : null;
          case PLOTSQUARED ->
              hooked("PlotSquared", "plots show")
                  ? PlotSquaredPlots.start(this.plugin, this.markers, this.config, shown)
                  : null;
          case SPAWN, WORLDBORDER, LOADED_CHUNKS -> null;
        };
    return task == null ? null : task::cancel;
  }

  private boolean hooked(final @NotNull String name, final @NotNull String shows) {
    if (!enabled(name)) {
      return false;
    }
    this.plugin.getLogger().info("Hooked into " + name + ", " + shows + " up on the map");
    return true;
  }

  private boolean enabled(final @NotNull String name) {
    return this.plugin.getServer().getPluginManager().isPluginEnabled(name);
  }

  @Override
  public @NotNull Collection<MapMarker> borders() {
    return enabled("ChunkyBorder")
        ? ChunkyBorders.borders(name -> {
          final @Nullable World world = this.plugin.getServer().getWorld(name);
          return world == null ? null : PaperWorlds.level(world);
        })
        : List.of();
  }
}
