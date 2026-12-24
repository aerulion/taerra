package net.aerulion.taerra.api.event.waypoint;

import java.util.UUID;
import net.aerulion.taerra.api.marker.Marker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a waypoint is deleted, after the deletion is saved.
 *
 * @param waypoint the waypoint as it was
 * @param owner the UUID of the player whose personal waypoint it is, or {@code null} for a shared
 *     one
 */
public record WaypointDeleteEvent(@NotNull Marker waypoint, @Nullable UUID owner)
    implements WaypointEvent {}
