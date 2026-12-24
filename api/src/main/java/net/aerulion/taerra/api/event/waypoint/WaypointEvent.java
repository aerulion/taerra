package net.aerulion.taerra.api.event.waypoint;

import java.util.UUID;
import net.aerulion.taerra.api.event.TaerraEvent;
import net.aerulion.taerra.api.marker.Marker;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** An event about one waypoint. */
@ApiStatus.NonExtendable
public interface WaypointEvent extends TaerraEvent {

  /**
   * Returns the waypoint, as it is after the change this event reports, or as it was before it was
   * deleted. A waypoint is a marker: a point, a line or an area.
   *
   * @return the waypoint
   */
  @NotNull
  Marker waypoint();

  /**
   * Returns the player whose personal waypoint this is.
   *
   * @return the owner's UUID, or {@code null} for a shared waypoint
   */
  @Nullable
  UUID owner();
}
