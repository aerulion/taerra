package net.aerulion.taerra.web.marker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.marker.PlayerLayer;
import net.aerulion.taerra.util.HexColors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MarkerPayloadSerializer {

  private MarkerPayloadSerializer() {
    super();
  }

  public static @NotNull List<Map<String, Object>> world(
      final @NotNull MapLayers registry,
      final @NotNull String worldId,
      final @NotNull Predicate<String> layerVisible,
      final @NotNull Predicate<String> layerPrivate,
      final @NotNull Function<String, String> layerIcon,
      final @NotNull Function<String, ServerLevel> worlds) {
    final @NotNull List<Map<String, Object>> layers = new ArrayList<>();
    for (final @NotNull MapLayer layer : registry.layers()) {
      if (!layerVisible.test(layer.id())) {
        continue;
      }
      final @NotNull List<Map<String, Object>> markers =
          layer.markers().stream()
              .filter(marker -> marker.world().equals(worldId))
              .map(marker -> marker(marker, worlds))
              .toList();
      if (!markers.isEmpty()) {
        layers.add(
            layer(
                layer.id(),
                layer.label(),
                layer.shownByDefault(),
                false,
                layerPrivate,
                layerIcon.apply(layer.id()),
                markers));
      }
    }
    return layers;
  }

  public static @NotNull List<Map<String, Object>> player(
      final @NotNull Collection<PlayerLayer> playerLayers,
      final @NotNull UUID player,
      final @NotNull String worldId,
      final @NotNull Predicate<String> layerVisible,
      final @NotNull Predicate<String> layerPrivate,
      final @NotNull Function<String, String> layerIcon,
      final @NotNull Function<String, ServerLevel> worlds) {
    final @NotNull List<Map<String, Object>> layers = new ArrayList<>();
    for (final @NotNull PlayerLayer layer : playerLayers) {
      if (!layerVisible.test(layer.id())) {
        continue;
      }
      final @NotNull List<Map<String, Object>> markers =
          layer.markers(player).stream()
              .filter(marker -> marker.world().equals(worldId))
              .map(marker -> marker(marker, worlds))
              .toList();
      if (!markers.isEmpty()) {
        layers.add(
            layer(
                layer.id(),
                layer.label(),
                layer.shownByDefault(),
                true,
                layerPrivate,
                layerIcon.apply(layer.id()),
                markers));
      }
    }
    return layers;
  }

  public static @NotNull List<Map<String, Object>> layer(
      final @NotNull String id,
      final @NotNull String label,
      final boolean shown,
      final @NotNull Collection<MapMarker> markers,
      final @NotNull Predicate<String> layerPrivate,
      final @NotNull BiConsumer<MapMarker, Map<String, Object>> extend,
      final @NotNull Function<String, ServerLevel> worlds) {
    return markers.isEmpty()
        ? List.of()
        : List.of(
            layer(
                id,
                label,
                shown,
                false,
                layerPrivate,
                null,
                markers.stream()
                    .map(marker -> {
                      final @NotNull Map<String, Object> data = marker(marker, worlds);
                      extend.accept(marker, data);
                      return data;
                    })
                    .toList()));
  }

  private static @NotNull Map<String, Object> layer(
      final @NotNull String id,
      final @NotNull String label,
      final boolean shown,
      final boolean personal,
      final @NotNull Predicate<String> layerPrivate,
      final @Nullable String icon,
      final @NotNull List<Map<String, Object>> markers) {
    final @NotNull Map<String, Object> layer = new HashMap<>();
    layer.put("id", id);
    layer.put("label", label);
    layer.put("shown", shown);
    layer.put("personal", personal);
    layer.put("private", layerPrivate.test(id));
    layer.put("markers", markers);
    if (icon != null) {
      layer.put("icon", icon);
    }
    return layer;
  }

  static @NotNull Map<String, Object> marker(
      final @NotNull MapMarker marker, final @NotNull Function<String, ServerLevel> worlds) {
    final @NotNull Map<String, Object> data = new HashMap<>();
    data.put("id", marker.id());
    data.put("label", marker.label());
    data.put(
        "details",
        marker.details().entrySet().stream()
            .map(row -> List.of(row.getKey(), row.getValue()))
            .toList());
    data.put("color", HexColors.format(marker.rgb()));
    data.put("description", marker.description());
    switch (marker.shape()) {
      case final MapMarker.@NotNull Point point -> {
        data.put("type", "point");
        data.put("position", xyz(point.position()));
        if (point.icon() != null) {
          data.put("icon", point.icon());
        }
      }
      case final MapMarker.@NotNull Line line -> {
        data.put("type", "line");
        data.put("points", line.points().stream().map(MarkerPayloadSerializer::xyz).toList());
        data.put("smooth", line.smooth());
      }
      case final MapMarker.@NotNull Area area -> {
        data.put("type", "area");
        data.put("points", xz(area.outline()));
        data.put("holes", area.holes().stream().map(MarkerPayloadSerializer::xz).toList());
        data.put("minY", area.minY());
        data.put("maxY", area.maxY());
        data.put("hollow", area.hollow());
        final @Nullable ServerLevel world = worlds.apply(marker.world());
        data.put(
            "fullHeight",
            world != null && area.minY() <= world.getMinY() && area.maxY() > world.getMaxY());
      }
    }
    return data;
  }

  private static @NotNull List<List<Double>> xz(final @NotNull List<Vec3> points) {
    return points.stream().map(point -> List.of(point.x(), point.z())).toList();
  }

  private static @NotNull List<Double> xyz(final @NotNull Vec3 point) {
    return List.of(point.x(), point.y(), point.z());
  }
}
