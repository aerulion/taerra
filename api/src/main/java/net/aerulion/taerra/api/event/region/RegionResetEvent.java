package net.aerulion.taerra.api.event.region;

import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a region's discoveries are reset in the region editor: every player who discovered it
 * sees it under fog again, until they walk back in.
 *
 * @param region the region
 */
public record RegionResetEvent(@NotNull Region region) implements RegionEvent {}
