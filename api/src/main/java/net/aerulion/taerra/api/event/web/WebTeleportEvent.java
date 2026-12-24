package net.aerulion.taerra.api.event.web;

import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.event.TaerraEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player teleports by clicking the web map or the mod's map, before the teleport.
 * Cancelling it keeps the player where they are and the map tells them the teleport failed, so a
 * listener can charge for teleports, add a cooldown or block them in combat.
 *
 * <p>On Paper, the teleport that follows also fires Bukkit's {@code PlayerTeleportEvent} with the
 * cause {@code PLUGIN}.
 */
public final class WebTeleportEvent implements TaerraEvent {

  private final @NotNull UUID player;
  private final @NotNull String world;
  private final @NotNull Position to;
  private boolean cancelled;

  /**
   * Creates the event.
   *
   * @param player the UUID of the player who teleports
   * @param world the key of the world the player lands in
   * @param to where the player lands
   */
  @ApiStatus.Internal
  public WebTeleportEvent(
      final @NotNull UUID player, final @NotNull String world, final @NotNull Position to) {
    super();
    this.player = player;
    this.world = world;
    this.to = to;
  }

  /**
   * Returns the player who teleports.
   *
   * @return the player's UUID
   */
  public @NotNull UUID player() {
    return this.player;
  }

  /**
   * Returns the world the player lands in.
   *
   * @return the world's key
   */
  public @NotNull String world() {
    return this.world;
  }

  /**
   * Returns where the player lands.
   *
   * @return the destination
   */
  public @NotNull Position to() {
    return this.to;
  }

  /**
   * Returns whether a listener stopped the teleport.
   *
   * @return {@code true} if the player stays where they are
   */
  public boolean isCancelled() {
    return this.cancelled;
  }

  /**
   * Stops the teleport, or lets it happen after all.
   *
   * @param cancel {@code true} to keep the player where they are
   */
  public void setCancelled(final boolean cancel) {
    this.cancelled = cancel;
  }
}
