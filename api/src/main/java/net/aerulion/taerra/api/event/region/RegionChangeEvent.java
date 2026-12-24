package net.aerulion.taerra.api.event.region;

import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a region is edited and saved in the region editor: its name, color, fog, chunks or
 * whether it is discoverable. Saving a region without changing it fires nothing.
 *
 * @param previous the region as it was before the change
 * @param region the region
 */
public record RegionChangeEvent(@NotNull Region previous, @NotNull Region region)
    implements RegionEvent {}
