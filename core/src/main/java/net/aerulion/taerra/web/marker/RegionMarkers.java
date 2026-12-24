package net.aerulion.taerra.web.marker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.region.MapRegion;
import net.aerulion.taerra.region.RegionShapes;
import net.aerulion.taerra.region.RegionVisibility;
import net.aerulion.taerra.web.auth.Viewer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class RegionMarkers {

  public static final @NotNull String LAYER = "regions";
  public static final @NotNull String LABEL = "Map regions";

  private RegionMarkers() {
    super();
  }

  public static @NotNull List<Map<String, Object>> layer(
      final @NotNull RegionVisibility visibility,
      final @NotNull Viewer viewer,
      final @NotNull String worldName,
      final @NotNull String label,
      final boolean shown,
      final @NotNull Predicate<String> layerPrivate,
      final @NotNull Function<String, ServerLevel> worlds) {
    final @NotNull List<MapMarker> markers = new ArrayList<>();
    final @NotNull Map<String, Map<String, Object>> extras = new HashMap<>();
    for (final @NotNull MapRegion region : visibility.regions().in(worldName)) {
      final boolean revealed =
          visibility.revealed(viewer.uuid(), viewer.canSeeThroughFog(), region);
      final long discovered = visibility.discoveredAt(viewer.uuid(), region);
      final @NotNull List<List<Vec3>> rings =
          RegionShapes.rings(region.chunks()).stream()
              .map(ring ->
                  ring.stream().map(corner -> new Vec3(corner[0] << 4, 0, corner[1] << 4)).toList())
              .toList();
      final @NotNull String id = "region:" + region.id() + "/0";
      if (!revealed) {
        extras.put(id, Map.of("muted", true));
      } else if (discovered > 0L) {
        extras.put(id, Map.of("discovered", discovered));
      }
      markers.add(
          new MapMarker(
                  id,
                  worldName,
                  new MapMarker.Area(
                      rings.getFirst(), rings.subList(1, rings.size()), 63, 64, !revealed),
                  revealed ? region.name() : "")
              .withRgb(region.color()));
    }
    return MarkerPayloadSerializer.layer(
        LAYER,
        label,
        shown,
        markers,
        layerPrivate,
        (marker, data) -> data.putAll(extras.getOrDefault(marker.id(), Map.of())),
        worlds);
  }
}
