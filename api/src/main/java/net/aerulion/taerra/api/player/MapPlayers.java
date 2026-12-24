package net.aerulion.taerra.api.player;

import java.util.UUID;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Hides players from the map, the way TAERRA hides invisible and vanished players. Get it from
 * {@link net.aerulion.taerra.api.TaerraApi#players()}.
 *
 * <p>A hidden player is left out for everyone but staff with {@code taerra.see.hidden-players}, who
 * still see them, marked as hidden. Each plugin or mod hides a player for itself, and the player
 * stays hidden while any of them does. Hiding lasts until you show the player again or your plugin
 * is disabled, through rejoins, but not through restarts of TAERRA. All methods are thread safe.
 */
@ApiStatus.NonExtendable
public interface MapPlayers {

  /**
   * Hides a player from the map.
   *
   * @param owner your plugin's name or your mod's id
   * @param player the player's UUID
   * @throws IllegalArgumentException if the owner is not installed
   */
  void hide(@NotNull String owner, @NotNull UUID player);

  /**
   * Stops hiding a player. They show again once no other plugin or mod hides them and nothing else
   * does, like invisibility.
   *
   * @param owner your plugin's name or your mod's id
   * @param player the player's UUID
   * @throws IllegalArgumentException if the owner is not installed
   */
  void show(@NotNull String owner, @NotNull UUID player);

  /**
   * Returns whether the map hides a player for any reason: a plugin or mod hiding them,
   * invisibility, a vanish plugin or the Vanish mod, or {@code taerra.hide}. For a player who is
   * offline only the first counts.
   *
   * <p>Players in spectator mode are never hidden: they show up in the player list like players in
   * a world the viewer cannot see, with their name but without their world and position. Staff with
   * {@code taerra.see.hidden-players} still see where they are, marked as hidden.
   *
   * @param player the player's UUID
   * @return {@code true} if the player is hidden from the map
   */
  boolean hidden(@NotNull UUID player);
}
