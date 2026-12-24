package net.aerulion.taerra.waypoint;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.aerulion.taerra.marker.MapMarker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public sealed interface Waypoints permits WaypointsImpl {

  String LAYER = "waypoints";
  String GROUP_LAYER = "waypoints.";
  String PLACED = "waypoint:";

  static @NotNull String markerId(final @NotNull String name) {
    return PLACED + name.toLowerCase(Locale.ROOT);
  }

  static @NotNull List<Vec3> outline(final @NotNull List<Vec3> points) {
    final @NotNull List<Vec3> kept = new ArrayList<>(points);
    boolean changed = true;
    while (changed && kept.size() >= 3) {
      changed = false;
      for (int i = 0; i < kept.size() && kept.size() >= 3; i++) {
        final @NotNull Vec3 previous = kept.get(Math.floorMod(i - 1, kept.size()));
        final @NotNull Vec3 point = kept.get(i);
        final @NotNull Vec3 next = kept.get((i + 1) % kept.size());
        final double cross =
            (point.x() - previous.x()) * (next.z() - point.z())
                - (point.z() - previous.z()) * (next.x() - point.x());
        if (cross == 0) {
          kept.remove(i);
          changed = true;
          i--;
        }
      }
    }
    return List.copyOf(kept);
  }

  static @Nullable String groupLayerId(final @Nullable String group) {
    if (group == null) {
      return null;
    }
    final @NotNull String slug =
        Normalizer.normalize(group.strip().replace("ß", "ss"), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_|_$", "");
    return slug.isEmpty() ? null : GROUP_LAYER + slug;
  }

  void load();

  void add(@NotNull String name, @NotNull String world, @NotNull BlockPos at, int rgb);

  void add(@NotNull MapMarker marker, @Nullable String group);

  void hideByDefault(@NotNull String group);

  void addAll(@NotNull Collection<Waypoint> waypoints);

  boolean remove(@NotNull String name);

  @Nullable
  String layerOf(@NotNull String name);

  @NotNull
  List<String> names();

  @NotNull
  List<MapMarker> all();

  @NotNull
  List<Group> groups();

  record Group(@NotNull String id, @NotNull String label) {}

  record Waypoint(
      @NotNull String name,
      @NotNull String world,
      @NotNull BlockPos at,
      int rgb,
      @Nullable String icon,
      @Nullable String group) {}
}
