package net.aerulion.taerra.api;

import java.util.Collection;
import java.util.function.Consumer;
import net.aerulion.taerra.api.event.Events;
import net.aerulion.taerra.api.marker.MarkerIcons;
import net.aerulion.taerra.api.marker.MarkerRegistry;
import net.aerulion.taerra.api.navigation.Navigation;
import net.aerulion.taerra.api.player.MapPlayers;
import net.aerulion.taerra.api.region.Regions;
import net.aerulion.taerra.api.waypoint.Waypoints;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Entry point to the TAERRA API. All methods are thread safe unless they say otherwise.
 *
 * <p>TAERRA runs as long as its server: on a server from start to stop, in singleplayer once for
 * every world the player opens. Each time it starts anew, with an API of its own, and everything
 * added through the last one is gone. So set up your layers, icons and listeners in {@link
 * #onStart}, and don't keep the API beyond that run.
 */
@ApiStatus.NonExtendable
public interface TaerraApi {

  /**
   * Returns the API of the running TAERRA.
   *
   * @return the API
   * @throws IllegalStateException if TAERRA is not running
   */
  static @NotNull TaerraApi get() {
    final @Nullable TaerraApi api = ApiProvider.running();
    if (api == null) {
      throw new IllegalStateException("TAERRA is not running");
    }
    return api;
  }

  /**
   * Hands you the API every time TAERRA starts, on the server thread, and right away on this thread
   * if it is already running. Call it once: when your plugin is enabled, or in your mod's
   * initializer.
   *
   * @param listener what to do with the API
   */
  static void onStart(final @NotNull Consumer<? super TaerraApi> listener) {
    ApiProvider.onStart(listener);
  }

  /**
   * Returns the events TAERRA fires.
   *
   * @return the events
   */
  @NotNull
  Events events();

  /**
   * Returns the registry of the map's marker layers.
   *
   * @return the marker registry
   */
  @NotNull
  MarkerRegistry markers();

  /**
   * Returns the icons point markers can show.
   *
   * @return the marker icons
   */
  @NotNull
  MarkerIcons icons();

  /**
   * Returns the map's regions, and which players discovered them.
   *
   * @return the regions
   */
  @NotNull
  Regions regions();

  /**
   * Returns the shared and personal waypoints.
   *
   * @return the waypoints
   */
  @NotNull
  Waypoints waypoints();

  /**
   * Returns where players navigate to.
   *
   * @return the navigation targets
   */
  @NotNull
  Navigation navigation();

  /**
   * Returns how players show on the map.
   *
   * @return the map's players
   */
  @NotNull
  MapPlayers players();

  /**
   * Returns the web map's address: {@code web.public-url}, or without it the server's address and
   * the map's port, which only reaches players on the same network. In singleplayer it only opens
   * on the player's own computer.
   *
   * @return the map's address, without a trailing slash
   */
  @NotNull
  String mapUrl();

  /**
   * Returns a link that opens the web map on a world. Viewers see it only if they may see that
   * world.
   *
   * @param world the world's key
   * @return the link
   * @throws IllegalArgumentException if the world is not a key like {@code minecraft:overworld}
   */
  @NotNull
  String mapUrl(@NotNull String world);

  /**
   * Returns a link that opens the web map centered on a place, for a chat message or a Discord bot.
   * Viewers see the place only if they may see its world.
   *
   * @param world the world's key
   * @param position the place
   * @return the link
   * @throws IllegalArgumentException if the world is not a key like {@code minecraft:overworld}
   */
  @NotNull
  String mapUrl(@NotNull String world, @NotNull Position position);

  /**
   * Tells the map that blocks changed in a way the server does not report, such as a plugin writing
   * chunks directly, so their tiles are rendered again with the next scheduled re-render. Worlds
   * the map does not show are ignored.
   *
   * @param world the key of the blocks' world
   * @param blocks a position in each changed block
   * @throws IllegalArgumentException if the world is not a key like {@code minecraft:overworld}
   */
  void blocksChanged(@NotNull String world, @NotNull Collection<Position> blocks);

  /**
   * Tells the map that every block in a box changed, like {@link #blocksChanged(String,
   * Collection)} but without listing each block. Corners are inclusive and may be given in any
   * order; heights outside the world are clamped to it.
   *
   * @param world the key of the box's world
   * @param x1 the x coordinate of one corner
   * @param y1 the y coordinate of one corner
   * @param z1 the z coordinate of one corner
   * @param x2 the x coordinate of the opposite corner
   * @param y2 the y coordinate of the opposite corner
   * @param z2 the z coordinate of the opposite corner
   * @throws IllegalArgumentException if the world is not a key like {@code minecraft:overworld}
   */
  void areaChanged(@NotNull String world, int x1, int y1, int z1, int x2, int y2, int z2);
}
