package net.aerulion.taerra.integration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.world.WorldBorders;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.popcraft.chunky.platform.util.Vector2;
import org.popcraft.chunky.shape.AbstractEllipse;
import org.popcraft.chunky.shape.AbstractPolygon;
import org.popcraft.chunky.shape.Shape;
import org.popcraft.chunkyborder.BorderData;
import org.popcraft.chunkyborder.ChunkyBorderProvider;

final class ChunkyBorders {

  private static final double MAX_CURVE_ERROR = 0.5;
  private static final int MIN_ELLIPSE_SEGMENTS = 8;

  private ChunkyBorders() {
    super();
  }

  static @NotNull Collection<MapMarker> borders() {
    final @NotNull List<MapMarker> borders = new ArrayList<>();
    for (final @NotNull BorderData data : ChunkyBorderProvider.get().getBorders().values()) {
      final @Nullable World world = Bukkit.getWorld(data.getWorld());
      final @Nullable MapMarker border =
          world == null ? null : marker(PaperWorlds.level(world), data.getBorder());
      if (border != null) {
        borders.add(border);
      }
    }
    return borders;
  }

  static int ellipseSegments(final double radius) {
    final double halfAngle = Math.acos(Math.max(-1, 1 - MAX_CURVE_ERROR / radius));
    return Math.max(MIN_ELLIPSE_SEGMENTS, (int) Math.ceil(Math.PI / halfAngle));
  }

  private static @Nullable MapMarker marker(
      final @NotNull ServerLevel level, final @NotNull Shape shape) {
    final @NotNull List<Vec3> outline = new ArrayList<>();
    switch (shape) {
      case final @NotNull AbstractPolygon polygon -> {
        for (final @NotNull Vector2 point : polygon.points()) {
          outline.add(new Vec3(point.getX(), 0, point.getZ()));
        }
      }
      case final @NotNull AbstractEllipse ellipse -> {
        final @NotNull Vector2 center = ellipse.center();
        final @NotNull Vector2 radii = ellipse.radii();
        final int segments = ellipseSegments(Math.max(radii.getX(), radii.getZ()));
        for (int i = 0; i < segments; i++) {
          final double angle = 2 * Math.PI * i / segments;
          outline.add(
              new Vec3(
                  center.getX() + radii.getX() * Math.cos(angle),
                  0,
                  center.getZ() + radii.getZ() * Math.sin(angle)));
        }
      }
      default -> {
        return null;
      }
    }
    final @NotNull String world = WorldKeys.id(level);
    return new MapMarker(
            world + "/chunky",
            world,
            new MapMarker.Area(outline, List.of(), level.getMinY(), level.getMaxY() + 1, true),
            "World border")
        .withRgb(WorldBorders.RGB)
        .withDetails(Map.of("shape", shape.name()));
  }
}
