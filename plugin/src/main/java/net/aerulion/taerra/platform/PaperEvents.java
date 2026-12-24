package net.aerulion.taerra.platform;

import java.util.UUID;
import net.aerulion.taerra.api.event.region.RegionChangeEvent;
import net.aerulion.taerra.api.event.region.RegionCreateEvent;
import net.aerulion.taerra.api.event.region.RegionDeleteEvent;
import net.aerulion.taerra.api.event.region.RegionDiscoverEvent;
import net.aerulion.taerra.api.event.region.RegionResetEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointChangeEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointCreateEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointDeleteEvent;
import net.aerulion.taerra.api.event.web.WebLoginEvent;
import net.aerulion.taerra.api.event.web.WebLogoutEvent;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.marker.PaperMarkers;
import net.aerulion.taerra.region.MapRegion;
import net.aerulion.taerra.region.RegionImpl;
import net.aerulion.taerra.util.Events;
import net.aerulion.taerra.web.auth.WebSessions;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record PaperEvents(@NotNull Plugin plugin) implements MapEvents {

  private @Nullable OfflinePlayer player(final @Nullable UUID owner) {
    return owner == null ? null : this.plugin.getServer().getOfflinePlayer(owner);
  }

  @Override
  public void waypointCreated(final @NotNull MapMarker waypoint, final @Nullable UUID owner) {
    Events.fire(this.plugin, new WaypointCreateEvent(PaperMarkers.api(waypoint), player(owner)));
  }

  @Override
  public void waypointChanged(
      final @NotNull MapMarker previous,
      final @NotNull MapMarker waypoint,
      final @Nullable UUID owner) {
    Events.fire(
        this.plugin,
        new WaypointChangeEvent(
            PaperMarkers.api(previous), PaperMarkers.api(waypoint), player(owner)));
  }

  @Override
  public void waypointDeleted(final @NotNull MapMarker waypoint, final @Nullable UUID owner) {
    Events.fire(this.plugin, new WaypointDeleteEvent(PaperMarkers.api(waypoint), player(owner)));
  }

  @Override
  public void regionCreated(final @NotNull MapRegion region) {
    Events.fire(this.plugin, new RegionCreateEvent(new RegionImpl(region)));
  }

  @Override
  public void regionChanged(final @NotNull MapRegion previous, final @NotNull MapRegion region) {
    Events.fire(
        this.plugin, new RegionChangeEvent(new RegionImpl(previous), new RegionImpl(region)));
  }

  @Override
  public void regionDeleted(final @NotNull MapRegion region) {
    Events.fire(this.plugin, new RegionDeleteEvent(new RegionImpl(region)));
  }

  @Override
  public void regionReset(final @NotNull MapRegion region) {
    Events.fire(this.plugin, new RegionResetEvent(new RegionImpl(region)));
  }

  @Override
  public void regionDiscovered(
      final @NotNull UUID player, final @NotNull MapRegion region, final boolean entered) {
    final @Nullable Player online = this.plugin.getServer().getPlayer(player);
    if (online != null) {
      Events.fire(
          this.plugin,
          new RegionDiscoverEvent(
              online,
              new RegionImpl(region),
              entered ? RegionDiscoverEvent.Cause.ENTERED : RegionDiscoverEvent.Cause.PLUGIN));
    }
  }

  @Override
  public void loggedIn(final WebSessions.@NotNull Session session, final boolean game) {
    Events.fire(
        this.plugin,
        new WebLoginEvent(
            this.plugin.getServer().getOfflinePlayer(session.uuid()),
            game,
            session.device() == null ? null : session.device().browser(),
            session.device() == null ? null : session.device().os()));
  }

  @Override
  public void loggedOut(final WebSessions.@NotNull Session session, final boolean game) {
    Events.fire(
        this.plugin,
        new WebLogoutEvent(
            this.plugin.getServer().getOfflinePlayer(session.uuid()),
            game,
            session.device() == null ? null : session.device().browser(),
            session.device() == null ? null : session.device().os()));
  }
}
