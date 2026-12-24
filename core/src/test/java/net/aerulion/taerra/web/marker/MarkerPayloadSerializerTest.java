package net.aerulion.taerra.web.marker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkerPayloadSerializerTest {

  private static final @NotNull String OVERWORLD = "minecraft:overworld";

  private static @NotNull MapMarker point(
      final @NotNull String id, final @NotNull String world, final @Nullable String icon) {
    return new MapMarker(id, world, new MapMarker.Point(new Vec3(0, 64, 0), icon), id);
  }

  @Test
  @DisplayName("a world's payload lists only the layers and markers in that world")
  void filtersByWorld() {
    final @NotNull MapLayers registry = new MapLayers();
    registry
        .layer("paths", "Paths", false)
        .set(
            new MapMarker(
                    "road",
                    OVERWORLD,
                    new MapMarker.Line(List.of(new Vec3(0, 64, 0), new Vec3(10, 70, 5)), true),
                    "Road")
                .withDetails(Map.of("Built by", "Alex"))
                .withRgb(0x4FA3E0));
    registry.layer("nether", "Nether").set(point("portal", "minecraft:the_nether", null));

    final @NotNull List<Map<String, Object>> layers =
        MarkerPayloadSerializer.world(
            registry, OVERWORLD, _ -> true, _ -> false, _ -> null, _ -> null);

    assertEquals(1, layers.size());
    assertEquals("paths", layers.getFirst().get("id"));
    assertEquals(false, layers.getFirst().get("shown"));
    final Map<?, ?> road = (Map<?, ?>) ((List<?>) layers.getFirst().get("markers")).getFirst();
    assertEquals("line", road.get("type"));
    assertEquals(true, road.get("smooth"));
    assertEquals("#4fa3e0", road.get("color"));
    assertEquals(List.of(List.of(0.0, 64.0, 0.0), List.of(10.0, 70.0, 5.0)), road.get("points"));
    assertEquals(List.of(List.of("Built by", "Alex")), road.get("details"));
  }

  @Test
  @DisplayName("a point names its own icon and its layer the icon its other points fall back to")
  void icons() {
    final @NotNull MapLayers registry = new MapLayers();
    registry
        .layer("shops", "Shops")
        .setAll(
            List.of(point("bakery", OVERWORLD, "taerra:shop"), point("forge", OVERWORLD, null)));

    final @NotNull Map<String, Object> layer =
        MarkerPayloadSerializer.world(
                registry, OVERWORLD, _ -> true, _ -> false, _ -> "taerra:home", _ -> null)
            .getFirst();

    assertEquals("taerra:home", layer.get("icon"));
    final @NotNull Map<Object, Object> icons = new HashMap<>();
    for (final Object marker : (List<?>) layer.get("markers")) {
      icons.put(((Map<?, ?>) marker).get("id"), ((Map<?, ?>) marker).get("icon"));
    }
    assertEquals("taerra:shop", icons.get("bakery"));
    assertNull(icons.get("forge"));
  }
}
