package net.aerulion.taerra.permission;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;

public enum TaerraPermission {
  LOGIN(
      "login",
      "Lets the user log in to the web map with '/taerra login', see and log out their devices"
          + " with '/taerra devices' and '/taerra logout', and be signed in by the mod.",
      Holders.EVERYONE),
  LOGOUT_OTHERS(
      "logout.others",
      "Lets the user log other players out of the web map with '/taerra logout <player>'.",
      Holders.OPERATORS),
  STATUS(
      "status",
      "Lets the user see what the renderer is doing with '/taerra status'.",
      Holders.OPERATORS),
  MODS(
      "mods",
      "Lets the user see who plays with the TAERRA mod with '/taerra mod'.",
      Holders.OPERATORS),
  DEBUG(
      "debug",
      "Lets the user copy the versions and setup a bug report needs with '/taerra debug'.",
      Holders.OPERATORS),
  TELEPORT(
      "teleport",
      "Lets the user teleport from the web map, the mod's map and their waypoint lists.",
      Holders.OPERATORS),
  RENDER_WORLD(
      "render.world",
      "Lets the user render a whole world again with '/taerra render full' or from the map, and"
          + " get told when a Chunky task left chunks to render.",
      Holders.OPERATORS),
  RENDER_AREA(
      "render.area",
      "Lets the user render an area again with '/taerra render radius' or by selecting chunks on"
          + " the map.",
      Holders.OPERATORS),
  RENDER_CANCEL(
      "render.cancel",
      "Lets the user cancel the running render with '/taerra render cancel' or from the map.",
      Holders.OPERATORS),
  RENDER_FLUSH(
      "render.flush",
      "Lets the user cancel the running render and drop every queued tile with '/taerra render"
          + " flush'.",
      Holders.OPERATORS),
  RENDER_IMAGE(
      "render.image",
      "Lets the user export a world as an image with '/taerra render image'.",
      Holders.OPERATORS),
  LIMIT(
      "limit",
      "Lets the user limit the area of a world the map renders with '/taerra limit'.",
      Holders.OPERATORS),
  CONFIG(
      "config",
      "Lets the user change settings and choose worlds with '/taerra config', on the web map and"
          + " in the mod.",
      Holders.OPERATORS),
  IMPORT(
      "import",
      "Lets the user bring markers over from dynmap with '/taerra import'.",
      Holders.OPERATORS),
  WAYPOINT_EDIT(
      "waypoint.edit",
      "Lets the user add, edit, move and remove the server's waypoints, areas and lines with"
          + " '/taerra waypoint' and on the map.",
      Holders.OPERATORS),
  WAYPOINT_PRIVATE_GROUPS(
      "waypoint.private-groups",
      "Lets the user create private waypoint groups on the map.",
      Holders.OPERATORS),
  WAYPOINT_PERSONAL(
      "waypoint.personal",
      "Lets the user keep their own waypoints, areas and lines only they see on the map.",
      Holders.EVERYONE),
  WAYPOINT_DEATH(
      "waypoint.death",
      "Saves where the user last died as one of their personal waypoints.",
      Holders.EVERYONE),
  ICON_EDIT(
      "icon.edit",
      "Lets the user upload, rename, replace and delete the server's map icons on the map and in"
          + " the mod.",
      Holders.OPERATORS),
  REGION_EDIT(
      "region.edit",
      "Lets the user draw, name, fog and remove regions on the map.",
      Holders.OPERATORS),
  REGION_RESET(
      "region.reset",
      "Lets a user with taerra.region.edit also reset who discovered a region, so it is fogged"
          + " for everyone again.",
      Holders.OPERATORS),
  SEE_HIDDEN_PLAYERS(
      "see.hidden-players",
      "Lets the user see hidden, vanished and anonymous players on the map.",
      Holders.OPERATORS),
  SEE_FOG(
      "see.fog",
      "Lets the user see through the fog of every region on the map, and the players in it.",
      Holders.OPERATORS),
  HIDE("hide", "Hides the player from the map.", Holders.NOBODY),
  ;

  private static final @NotNull Map<String, Holders> HOLDERS =
      Arrays.stream(values())
          .collect(
              Collectors.toUnmodifiableMap(TaerraPermission::node, TaerraPermission::grantedTo));

  private final @NotNull String node;
  private final @NotNull String description;
  private final @NotNull Holders grantedTo;

  TaerraPermission(
      final @NotNull String name,
      final @NotNull String description,
      final @NotNull Holders grantedTo) {
    this.node = "taerra." + name;
    this.description = description;
    this.grantedTo = grantedTo;
  }

  public static @NotNull Holders holders(final @NotNull String node) {
    return HOLDERS.getOrDefault(node, Holders.OPERATORS);
  }

  public @NotNull String node() {
    return this.node;
  }

  public @NotNull String description() {
    return this.description;
  }

  public @NotNull Holders grantedTo() {
    return this.grantedTo;
  }

  public enum Holders {
    EVERYONE,
    OPERATORS,
    NOBODY
  }
}
