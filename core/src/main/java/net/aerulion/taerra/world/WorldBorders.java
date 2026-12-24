package net.aerulion.taerra.world;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class WorldBorders {

  public static final int RGB = 0x3FA9F5;
  private static final long SYNC_INTERVAL_TICKS = 20L;

  private WorldBorders() {
    super();
  }

  public static @NotNull Platform.Task start(
      final @NotNull Platform platform,
      final @NotNull MapLayers layers,
      final @NotNull TaerraConfig config,
      final @NotNull Supplier<Collection<MapMarker>> others,
      final boolean shownByDefault) {
    final @NotNull MapLayer layer = layers.layer("worldborder", "World border", shownByDefault);
    return platform.repeat(
        () -> layer.setAll(borders(platform, config, others.get())), 20L, SYNC_INTERVAL_TICKS);
  }

  private static @NotNull Collection<MapMarker> borders(
      final @NotNull Platform platform,
      final @NotNull TaerraConfig config,
      final @NotNull Collection<MapMarker> others) {
    final @NotNull Map<String, MapMarker> borders = new HashMap<>();
    for (final @NotNull ServerLevel level : platform.server().getAllLevels()) {
      final @NotNull String world = WorldKeys.id(level);
      final @NotNull WorldBorder border = level.getWorldBorder();
      if (config.worldEnabled(world) && border.getSize() < WorldBorder.MAX_SIZE) {
        borders.put(world, vanilla(level, world, border));
      }
    }
    for (final @NotNull MapMarker other : others) {
      if (config.worldEnabled(other.world())) {
        borders.merge(
            other.world(), other, (kept, added) -> area(added) < area(kept) ? added : kept);
      }
    }
    return borders.values();
  }

  private static @NotNull MapMarker vanilla(
      final @NotNull ServerLevel level,
      final @NotNull String world,
      final @NotNull WorldBorder border) {
    final double half = border.getSize() / 2;
    final double minX = border.getCenterX() - half;
    final double minZ = border.getCenterZ() - half;
    final double maxX = border.getCenterX() + half;
    final double maxZ = border.getCenterZ() + half;
    return new MapMarker(
            world + "/vanilla",
            world,
            new MapMarker.Area(
                List.of(
                    new Vec3(minX, 0, minZ),
                    new Vec3(maxX, 0, minZ),
                    new Vec3(maxX, 0, maxZ),
                    new Vec3(minX, 0, maxZ)),
                List.of(),
                level.getMinY(),
                level.getMaxY() + 1,
                true),
            "World border")
        .withRgb(RGB);
  }

  static double area(final @NotNull MapMarker marker) {
    final @NotNull List<Vec3> outline = ((MapMarker.Area) marker.shape()).outline();
    double sum = 0;
    for (int i = 0; i < outline.size(); i++) {
      final @NotNull Vec3 a = outline.get(i);
      final @NotNull Vec3 b = outline.get((i + 1) % outline.size());
      sum += a.x() * b.z() - b.x() * a.z();
    }
    return Math.abs(sum) / 2;
  }
}
