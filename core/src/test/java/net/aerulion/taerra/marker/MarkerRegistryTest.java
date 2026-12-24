package net.aerulion.taerra.marker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.marker.AreaMarker;
import net.aerulion.taerra.api.marker.Marker;
import net.aerulion.taerra.api.marker.MarkerLayer;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkerRegistryTest {

  private static final @NotNull String OVERWORLD = "minecraft:overworld";
  private static final @NotNull String NETHER = "minecraft:the_nether";
  private static final @NotNull TestPlatform PLATFORM = new TestPlatform(new File("unused"));
  private static final @NotNull String TAERRA = "taerra";

  private static @NotNull AreaMarker square(
      final @NotNull String id, final @NotNull String world, final int size) {
    return Marker.polygon(
        id,
        world,
        List.of(
            new Position(0, 0, 0),
            new Position(size, 0, 0),
            new Position(size, 0, size),
            new Position(0, 0, size)),
        60,
        80,
        id);
  }

  @Test
  @DisplayName(
      "only markers that differ announce their world and layer, so a wholesale resync is cheap")
  void setAllAnnouncesOnlyChanges() {
    final @NotNull MapLayers layers = new MapLayers();
    final @NotNull MarkerRegistryImpl registry = new MarkerRegistryImpl(PLATFORM, layers);
    final @NotNull MarkerLayer layer = registry.layer(TAERRA, "regions", "Regions");

    layer.setAll(List.of(square("spawn", OVERWORLD, 16), square("fortress", NETHER, 32)));
    assertEquals(
        Map.of("minecraft:overworld", Set.of("regions"), "minecraft:the_nether", Set.of("regions")),
        layers.drainChangedLayers());

    layer.setAll(List.of(square("spawn", OVERWORLD, 16), square("fortress", NETHER, 32)));
    assertTrue(layers.drainChangedLayers().isEmpty());

    layer.setAll(List.of(square("spawn", OVERWORLD, 20)));
    assertEquals(
        Map.of("minecraft:overworld", Set.of("regions"), "minecraft:the_nether", Set.of("regions")),
        layers.drainChangedLayers());
    assertEquals(1, layer.markers().size());

    layer.set(square("spawn", OVERWORLD, 20).withColor(0xFF0000));
    assertEquals(Map.of("minecraft:overworld", Set.of("regions")), layers.drainChangedLayers());
  }

  @Test
  @DisplayName("a marker refuses too few points, and a world or an icon that is not a key")
  void markersCheckTheirArguments() {
    final @NotNull Position corner = new Position(1, 64, 1);
    assertThrows(
        IllegalArgumentException.class, () -> Marker.line("l", OVERWORLD, List.of(corner), null));
    assertThrows(
        IllegalArgumentException.class, () -> Marker.point("p", "overworld", corner, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> Marker.point("p", OVERWORLD, corner, null).withIcon("Towns:Spawn"));
    assertEquals(
        Marker.cuboid("c", OVERWORLD, corner, new Position(4, 60, -2), null),
        Marker.cuboid("c", OVERWORLD, new Position(4, 64, 1), new Position(1, 60, -2), null));
  }

  @Test
  @DisplayName("a marker comes back from its layer as it was set, in every shape")
  void markersSurviveTheirLayer() {
    final @NotNull MarkerLayer layer =
        new MarkerRegistryImpl(PLATFORM, new MapLayers()).layer(TAERRA, "all", "All");
    final @NotNull List<Marker> markers =
        List.of(
            Marker.point("p", OVERWORLD, new Position(1.5, 64, -2.5), "P").withIcon("towns:spawn"),
            Marker.line("l", NETHER, List.of(new Position(0, 1, 2), new Position(3, 4, 5)), null)
                .smoothed()
                .withDescription("Road"),
            square("a", OVERWORLD, 16)
                .withHoles(
                    List.of(
                        List.of(
                            new Position(1, 0, 1), new Position(2, 0, 1), new Position(2, 0, 2))))
                .hollowed()
                .withDetails(Map.of("Owner", "Alex"))
                .withColor(0xFF0000));

    layer.setAll(markers);

    markers.forEach(marker -> assertEquals(marker, layer.get(marker.id())));
    assertEquals(markers.getFirst(), layer.remove("p"));
    assertNull(layer.get("p"));
  }

  @Test
  @DisplayName("removing a layer takes its markers off the map")
  void removeLayerClears() {
    final @NotNull MapLayers layers = new MapLayers();
    final @NotNull MarkerRegistryImpl registry = new MarkerRegistryImpl(PLATFORM, layers);
    registry.layer(TAERRA, "regions", "Regions").set(square("spawn", OVERWORLD, 16));
    layers.drainChangedLayers();

    registry.removeLayer("regions");
    assertEquals(Map.of("minecraft:overworld", Set.of("regions")), layers.drainChangedLayers());
    assertTrue(registry.layers().isEmpty());
  }

  @Test
  @DisplayName("a layer belongs to one plugin and goes when that plugin is disabled")
  void layersFollowTheirOwner() {
    final @NotNull MapLayers layers = new MapLayers();
    final @NotNull MarkerRegistryImpl registry = new MarkerRegistryImpl(PLATFORM, layers);
    final @NotNull String shops = "Shops";
    registry.layer(shops, "shops", "Shops").set(square("market", OVERWORLD, 8));
    registry.layer(TAERRA, "regions", "Regions");

    assertEquals("shops", registry.layer(shops, "shops", "Shops").owner());
    assertThrows(IllegalArgumentException.class, () -> registry.layer(TAERRA, "shops", "Not mine"));

    registry.forget("shops");
    assertNull(registry.existingLayer("shops"));
    assertNotNull(registry.existingLayer("regions"));
  }
}
