package net.aerulion.taerra.api.event.region;

import java.util.UUID;
import net.aerulion.taerra.api.region.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player discovers a {@link Region#discoverable() discoverable} region, by walking
 * into it or through {@link net.aerulion.taerra.api.region.Regions#discover(UUID, Region)}, once
 * per player and region, after the discovery is saved. The region clears for that player on the
 * map, and for a named region TAERRA plays its sound and shows its toast or chat line, so a
 * listener only adds what it needs on top, like a reward.
 *
 * <p>Resetting a region in the editor lets every player discover it again, firing this event again.
 * It only fires for a player who is online, so discovering a region for an offline player fires
 * none, and neither does a player leaving in the moment between saving and firing.
 *
 * @param player the UUID of the player who discovered the region
 * @param region the region
 * @param cause how the player discovered it
 */
public record RegionDiscoverEvent(
    @NotNull UUID player, @NotNull Region region, @NotNull Cause cause) implements RegionEvent {

  /** How a player discovered a region. */
  public enum Cause {
    /** The player walked into the region. */
    ENTERED,
    /** A plugin or mod let the player discover it. */
    PLUGIN
  }
}
