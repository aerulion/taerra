package net.aerulion.taerra.api.event.region;

import net.aerulion.taerra.api.event.TaerraEvent;
import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/** An event about one region. */
@ApiStatus.NonExtendable
public interface RegionEvent extends TaerraEvent {

  /**
   * Returns the region, as it is after the change this event reports, or as it was before it was
   * removed.
   *
   * @return the region
   */
  @NotNull
  Region region();
}
