package net.aerulion.taerra.api.event.region;

import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a region is drawn and saved in the region editor.
 *
 * @param region the region
 */
public record RegionCreateEvent(@NotNull Region region) implements RegionEvent {}
