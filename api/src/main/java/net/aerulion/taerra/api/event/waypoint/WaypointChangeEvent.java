package net.aerulion.taerra.api.event.waypoint;

import java.util.UUID;
import net.aerulion.taerra.api.marker.Marker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a waypoint is changed and saved under the same name: moved, recolored, or given
 * another icon, description or shape. Moving it to another group or hiding a personal waypoint from
 * the map leaves the waypoint itself as it was and fires nothing.
 *
 * @param previous the waypoint as it was before the change
 * @param waypoint the waypoint
 * @param owner the UUID of the player whose personal waypoint it is, or {@code null} for a shared
 *     one
 */
public record WaypointChangeEvent(
    @NotNull Marker previous, @NotNull Marker waypoint, @Nullable UUID owner)
    implements WaypointEvent {}
