package net.aerulion.taerra.marker;

import java.util.List;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.marker.AreaMarker;
import net.aerulion.taerra.api.marker.LineMarker;
import net.aerulion.taerra.api.marker.Marker;
import net.aerulion.taerra.api.marker.PointMarker;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class ApiMarkers {

  private ApiMarkers() {
    super();
  }

  public static @NotNull MapMarker core(final @NotNull Marker marker) {
    return new MapMarker(
        marker.id(),
        marker.world(),
        switch (marker) {
          case final @NotNull PointMarker point ->
              new MapMarker.Point(core(point.position()), point.icon());
          case final @NotNull LineMarker line ->
              new MapMarker.Line(core(line.points()), line.smooth());
          case final @NotNull AreaMarker area ->
              new MapMarker.Area(
                  core(area.outline()),
                  area.holes().stream().map(ApiMarkers::core).toList(),
                  area.minY(),
                  area.maxY(),
                  area.hollow());
        },
        marker.label(),
        marker.details(),
        marker.description(),
        marker.color());
  }

  public static @NotNull Marker api(final @NotNull MapMarker marker) {
    final @NotNull String world = marker.world();
    final @NotNull Marker shaped =
        switch (marker.shape()) {
          case final MapMarker.@NotNull Point point ->
              Marker.point(marker.id(), world, api(point.position()), marker.label())
                  .withIcon(point.icon());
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
                    .withHoles(area.holes().stream().map(ApiMarkers::api).toList());
            yield area.hollow() ? filled.hollowed() : filled;
          }
        };
    return shaped
        .withColor(marker.rgb())
        .withDetails(marker.details())
        .withDescription(marker.description());
  }

  private static @NotNull Vec3 core(final @NotNull Position at) {
    return new Vec3(at.x(), at.y(), at.z());
  }

  private static @NotNull List<Vec3> core(final @NotNull List<Position> points) {
    return points.stream().map(ApiMarkers::core).toList();
  }

  private static @NotNull Position api(final @NotNull Vec3 at) {
    return new Position(at.x(), at.y(), at.z());
  }

  private static @NotNull List<Position> api(final @NotNull List<Vec3> points) {
    return points.stream().map(ApiMarkers::api).toList();
  }
}
