package net.aerulion.taerra.mod.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.aerulion.taerra.mod.pick.PickCache;
import net.aerulion.taerra.mod.tile.TileCache;
import net.aerulion.taerra.mod.web.model.Account;
import net.aerulion.taerra.mod.web.model.Device;
import net.aerulion.taerra.mod.web.model.Layer;
import net.aerulion.taerra.mod.web.model.MapConfig;
import net.aerulion.taerra.mod.web.model.MapIcon;
import net.aerulion.taerra.mod.web.model.NavigationTarget;
import net.aerulion.taerra.mod.web.model.PersonalWaypoint;
import net.aerulion.taerra.mod.web.model.Player;
import net.aerulion.taerra.mod.web.model.Progress;
import net.aerulion.taerra.mod.web.model.Regions;
import net.aerulion.taerra.mod.web.model.ServerSettings;
import net.aerulion.taerra.mod.web.model.Sky;
import net.aerulion.taerra.mod.web.model.Waypoint;
import net.aerulion.taerra.mod.web.model.WaypointGroup;
import net.aerulion.taerra.mod.web.model.World;
import org.jetbrains.annotations.Nullable;

public sealed interface WebMap permits WebMapImpl {

  String base();

  boolean unreachable();

  boolean live();

  @Nullable
  MapConfig config();

  List<World> worlds();

  @Nullable
  World world(@Nullable String name);

  List<Player> players();

  @Nullable
  Sky sky(String world);

  @Nullable
  Player player(@Nullable String uuid);

  double[] position(Player player);

  @Nullable
  Account account();

  @Nullable
  NavigationTarget navigation();

  long navigationVersion();

  void navigate(@Nullable NavigationTarget target);

  @Nullable
  Progress progress();

  List<Layer> markers(String world);

  boolean shown(Layer layer);

  void setShown(Layer layer, boolean shown);

  void waypointGroups(Consumer<List<WaypointGroup>> then);

  void saveWaypoint(
      Waypoint waypoint, boolean previousPersonal, boolean privateGroup, IntConsumer then);

  void deleteWaypoint(String world, String name, boolean personal, IntConsumer then);

  void teleport(String world, int x, @Nullable Integer y, int z, IntConsumer then);

  void devices(Consumer<@Nullable List<Device>> then);

  void personalWaypoints(Consumer<@Nullable List<PersonalWaypoint>> then);

  void setHidden(List<String> names, boolean hidden, IntConsumer then);

  void importWaypoints(
      String mode, JsonArray waypoints, BiConsumer<Integer, @Nullable String> then);

  void logOutDevice(String id, IntConsumer then);

  void settings(Consumer<@Nullable ServerSettings> then);

  void saveSettings(JsonObject edit, BiConsumer<Integer, @Nullable String> then);

  void setSettingsOpen(boolean open);

  void area(String action, String world, Collection<Long> chunks, IntConsumer then);

  Regions regions(String world);

  Set<String> revealed(String world);

  void saveRegion(
      String world,
      @Nullable String id,
      String name,
      String color,
      String fog,
      boolean discoverable,
      Collection<Long> chunks,
      BiConsumer<Integer, @Nullable String> then);

  void deleteRegion(String id, BiConsumer<Integer, @Nullable String> then);

  void resetRegion(String id, IntConsumer then);

  void render(String action, String world, IntConsumer then);

  List<MapIcon> icons();

  @Nullable
  MapIcon icon(@Nullable String id);

  default boolean hasIcon(final @Nullable String id) {
    return icon(id) != null;
  }

  int @Nullable [] iconPixels(MapIcon icon);

  void uploadIcon(String name, byte[] png, BiConsumer<Integer, @Nullable String> then);

  void updateIcon(MapIcon icon, @Nullable String name, byte @Nullable [] png, IntConsumer then);

  void deleteIcon(MapIcon icon, IntConsumer then);

  String link(
      String world, int x, @Nullable Integer y, int z, long zoom, boolean isometric, int rotation);

  TileCache tiles();

  PickCache picks();

  void addListener(WebMapListener listener);

  void removeListener(WebMapListener listener);

  void focus(@Nullable String world);

  void tick(String playerWorld);

  void move(String base, @Nullable String token);

  void close();
}
