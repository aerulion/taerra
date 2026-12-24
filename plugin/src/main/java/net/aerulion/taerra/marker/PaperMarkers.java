package net.aerulion.taerra.marker;

import java.util.List;
import java.util.Objects;
import net.aerulion.taerra.api.marker.AreaMarker;
import net.aerulion.taerra.api.marker.LineMarker;
import net.aerulion.taerra.api.marker.Marker;
import net.aerulion.taerra.api.marker.PointMarker;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperMarkers {

  private PaperMarkers() {
    super();
  }

  public static @NotNull MapMarker core(final @NotNull Marker marker) {
    return new MapMarker(
        marker.id(),
        marker.world().asString(),
        switch (marker) {
          case final @NotNull PointMarker point ->
              new MapMarker.Point(
                  core(point.position()), point.icon() == null ? null : point.icon().asString());
          case final @NotNull LineMarker line ->
              new MapMarker.Line(core(line.points()), line.smooth());
          case final @NotNull AreaMarker area ->
              new MapMarker.Area(
                  core(area.outline()),
                  area.holes().stream().map(PaperMarkers::core).toList(),
                  area.minY(),
                  area.maxY(),
                  area.hollow());
        },
        marker.label(),
        marker.details(),
        marker.description(),
        marker.color().asRGB() & 0xFFFFFF);
  }

  public static @NotNull Marker api(final @NotNull MapMarker marker) {
    final @NotNull NamespacedKey world =
        Objects.requireNonNull(NamespacedKey.fromString(marker.world()));
    final @NotNull Marker shaped =
        switch (marker.shape()) {
          case final MapMarker.@NotNull Point point ->
              Marker.point(marker.id(), world, api(point.position()), marker.label())
                  .withIcon(icon(point.icon()));
          case final MapMarker.@NotNull Line line -> {
            final @NotNull LineMarker straight =
                Marker.line(marker.id(), world, api(line.points()), marker.label());
            yield line.smooth() ? straight.smoothed() : straight;
          }
          case final MapMarker.@NotNull Area area -> {
            final @NotNull AreaMarker filled =
                Marker.polygon(
                        marker.id(),
                        world,
                        api(area.outline()),
                        area.minY(),
                        area.maxY(),
                        marker.label())
                    .withHoles(area.holes().stream().map(PaperMarkers::api).toList());
            yield area.hollow() ? filled.hollowed() : filled;
          }
        };
    return shaped
        .withColor(Color.fromRGB(marker.rgb()))
        .withDetails(marker.details())
        .withDescription(marker.description());
  }

  private static @Nullable NamespacedKey icon(final @Nullable String icon) {
    return icon == null ? null : NamespacedKey.fromString(icon);
  }

  private static @NotNull Vec3 core(final @NotNull Vector at) {
    return new Vec3(at.getX(), at.getY(), at.getZ());
  }

  private static @NotNull List<Vec3> core(final @NotNull List<Vector> points) {
    return points.stream().map(PaperMarkers::core).toList();
  }

  private static @NotNull Vector api(final @NotNull Vec3 at) {
    return new Vector(at.x(), at.y(), at.z());
  }

  private static @NotNull List<Vector> api(final @NotNull List<Vec3> points) {
    return points.stream().map(PaperMarkers::api).toList();
  }
}
