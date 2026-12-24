package net.aerulion.taerra.web.http.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.waypoint.PersonalWaypoints;
import net.aerulion.taerra.world.Bounds;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WaypointTransferTest {

  private static final @NotNull Bounds WORLD =
      new Bounds("minecraft:overworld", -64, 320, new WorldBorder());

  private static PersonalWaypoints.@NotNull Saved saved(final MapMarker.@NotNull Shape shape) {
    return new PersonalWaypoints.Saved(
        new MapMarker(PersonalWaypoints.markerId("Home"), "minecraft:overworld", shape, "Home")
            .withRgb(0x112233)
            .withDescription("Mine"),
        true);
  }

  @Test
  @DisplayName("exported points, lines and areas are imported as they were")
  void roundTrip() {
    for (final MapMarker.@NotNull Shape shape :
        List.of(
            new MapMarker.Point(new Vec3(1.5, 64, .5), "towns:spawn"),
            new MapMarker.Line(List.of(new Vec3(0, 64, 0), new Vec3(9, 70, 5)), true),
            new MapMarker.Area(
                List.of(new Vec3(0, 0, 0), new Vec3(16, 0, 0), new Vec3(16, 0, 16)), -64, 320))) {
      final PersonalWaypoints.@NotNull Saved saved = saved(shape);
      assertEquals(saved, WaypointTransfer.saved(WaypointTransfer.json(saved), WORLD));
    }
  }

  @Test
  @DisplayName("a point outside the border or without a position is left out")
  void rejectsInvalid() {
    assertNull(WaypointTransfer.saved(Map.of("name", "Far", "x", 4e7, "y", 64, "z", 0), WORLD));
    assertNull(WaypointTransfer.saved(Map.of("name", "Nowhere"), WORLD));
  }
}
