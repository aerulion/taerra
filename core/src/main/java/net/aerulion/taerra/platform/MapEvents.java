package net.aerulion.taerra.platform;

import java.util.UUID;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.region.MapRegion;
import net.aerulion.taerra.web.auth.WebSessions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface MapEvents {

  void waypointCreated(@NotNull MapMarker waypoint, @Nullable UUID owner);

  void waypointChanged(
      @NotNull MapMarker previous, @NotNull MapMarker waypoint, @Nullable UUID owner);

  void waypointDeleted(@NotNull MapMarker waypoint, @Nullable UUID owner);

  void regionCreated(@NotNull MapRegion region);

  void regionChanged(@NotNull MapRegion previous, @NotNull MapRegion region);

  void regionDeleted(@NotNull MapRegion region);

  void regionDiscovered(@NotNull UUID player, @NotNull MapRegion region, boolean entered);

  void regionReset(@NotNull MapRegion region);

  void loggedIn(WebSessions.@NotNull Session session, boolean game);

  void loggedOut(WebSessions.@NotNull Session session, boolean game);
}
