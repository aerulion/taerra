package net.aerulion.taerra.web.http.route;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.util.HexColors;
import net.aerulion.taerra.util.Keys;
import net.aerulion.taerra.util.Names;
import net.aerulion.taerra.waypoint.PersonalWaypoints;
import net.aerulion.taerra.waypoint.Waypoints;
import net.aerulion.taerra.world.Bounds;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class WaypointTransfer {

  static final int MAX_SHAPE_POINTS = 4096;
  private static final int DEFAULT_RGB = 0x3AB3DA;

  private WaypointTransfer() {
    super();
  }

  static @NotNull Map<String, Object> json(final @NotNull PersonalWaypoints.Saved saved) {
    final @NotNull MapMarker marker = saved.marker();
    final @NotNull Map<String, Object> entry = new LinkedHashMap<>();
    entry.put("name", marker.label());
    entry.put("world", marker.world());
    switch (marker.shape()) {
      case final @NotNull MapMarker.Point point -> {
        entry.put("type", "point");
        entry.put("x", Mth.floor(point.position().x()));
        entry.put("y", Mth.floor(point.position().y()));
        entry.put("z", Mth.floor(point.position().z()));
        if (point.icon() != null) {
          entry.put("icon", point.icon());
        }
      }
      case final @NotNull MapMarker.Area area -> {
        entry.put("type", "area");
        entry.put("points", area.outline().stream().map(at -> List.of(at.x(), at.z())).toList());
      }
      case final @NotNull MapMarker.Line line -> {
        entry.put("type", "line");
        entry.put(
            "points", line.points().stream().map(at -> List.of(at.x(), at.y(), at.z())).toList());
        entry.put("smooth", line.smooth());
      }
    }
    entry.put("color", HexColors.format(marker.rgb()));
    if (marker.description() != null) {
      entry.put("description", marker.description());
    }
    if (saved.hidden()) {
      entry.put("hidden", true);
    }
    return entry;
  }

  static @Nullable String world(final @NotNull Map<?, ?> entry) {
    return entry.get("world") instanceof final @NotNull String world ? world : null;
  }

  static @Nullable PersonalWaypoints.Saved saved(
      final @NotNull Map<?, ?> entry, final @NotNull Bounds bounds) {
    final @Nullable String name =
        entry.get("name") instanceof final @NotNull String text ? Names.of(text) : null;
    if (name == null) {
      return null;
    }
    final @Nullable MapMarker.Shape shape =
        switch (entry.get("type") instanceof final @NotNull String type ? type : "point") {
          case "point" -> point(entry, bounds);
          case "area" -> area(entry, bounds);
          case "line" -> line(entry, bounds);
          default -> null;
        };
    if (shape == null) {
      return null;
    }
    return new PersonalWaypoints.Saved(
        new MapMarker(
            PersonalWaypoints.markerId(name),
            bounds.world(),
            shape,
            name,
            Map.of(),
            Names.description(
                entry.get("description") instanceof final @NotNull String text ? text : null),
            HexColors.parseRgb(
                    entry.get("color") instanceof final @NotNull String color ? color : null)
                .orElse(DEFAULT_RGB)),
        Boolean.TRUE.equals(entry.get("hidden")));
  }

  private static @Nullable MapMarker.Point point(
      final @NotNull Map<?, ?> entry, final @NotNull Bounds bounds) {
    if (!(entry.get("x") instanceof final @NotNull Number x)
        || !(entry.get("y") instanceof final @NotNull Number y)
        || !(entry.get("z") instanceof final @NotNull Number z)
        || !Double.isFinite(x.doubleValue())
        || !Double.isFinite(y.doubleValue())
        || !Double.isFinite(z.doubleValue())) {
      return null;
    }
    final int blockX = (int) Math.floor(x.doubleValue());
    final int blockZ = (int) Math.floor(z.doubleValue());
    if (!bounds.inside(blockX, blockZ)) {
      return null;
    }
    final int blockY = Math.clamp((long) Math.floor(y.doubleValue()), bounds.minY(), bounds.maxY());
    return new MapMarker.Point(
        new Vec3(blockX + .5, blockY, blockZ + .5),
        entry.get("icon") instanceof final @NotNull String icon ? Keys.of(icon) : null);
  }

  private static @Nullable MapMarker.Area area(
      final @NotNull Map<?, ?> entry, final @NotNull Bounds bounds) {
    final @Nullable List<Vec3> points = points(entry, bounds, 2);
    if (points == null || points.size() < 3) {
      return null;
    }
    final @NotNull List<Vec3> outline = Waypoints.outline(points);
    return outline.size() < 3 ? null : new MapMarker.Area(outline, bounds.minY(), bounds.maxY());
  }

  private static @Nullable MapMarker.Line line(
      final @NotNull Map<?, ?> entry, final @NotNull Bounds bounds) {
    final @Nullable List<Vec3> points = points(entry, bounds, 3);
    return points == null || points.size() < 2
        ? null
        : new MapMarker.Line(points, Boolean.TRUE.equals(entry.get("smooth")));
  }

  private static @Nullable List<Vec3> points(
      final @NotNull Map<?, ?> entry, final @NotNull Bounds bounds, final int size) {
    if (!(entry.get("points") instanceof final @NotNull List<?> list)
        || list.size() > MAX_SHAPE_POINTS) {
      return null;
    }
    final @NotNull List<Vec3> points = new ArrayList<>();
    for (final @Nullable Object item : list) {
      if (!(item instanceof final @NotNull List<?> point) || point.size() != size) {
        return null;
      }
      final double[] values = new double[size];
      for (int i = 0; i < size; i++) {
        if (!(point.get(i) instanceof final @NotNull Number number)
            || !Double.isFinite(number.doubleValue())) {
          return null;
        }
        values[i] = number.doubleValue();
      }
      final double x = values[0];
      final double z = values[size - 1];
      if (!bounds.near(x, z)) {
        return null;
      }
      points.add(
          new Vec3(x, size == 3 ? Math.clamp(values[1], bounds.minY(), bounds.maxY()) : 0, z));
    }
    return points;
  }
}
