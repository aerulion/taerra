package net.aerulion.taerra.api.event.region;

import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a region is removed in the region editor, after its fog is gone from the map.
 *
 * @param region the region as it was
 */
public record RegionDeleteEvent(@NotNull Region region) implements RegionEvent {}
