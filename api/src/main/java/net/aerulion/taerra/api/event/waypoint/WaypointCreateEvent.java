package net.aerulion.taerra.api.event.waypoint;

import java.util.UUID;
import net.aerulion.taerra.api.marker.Marker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a waypoint is created, after it is saved.
 *
 * @param waypoint the waypoint
 * @param owner the UUID of the player whose personal waypoint it is, or {@code null} for a shared
 *     one
 */
public record WaypointCreateEvent(@NotNull Marker waypoint, @Nullable UUID owner)
    implements WaypointEvent {}
