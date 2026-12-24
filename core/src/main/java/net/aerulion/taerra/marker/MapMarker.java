package net.aerulion.taerra.marker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record MapMarker(
    @NotNull String id,
    @NotNull String world,
    @NotNull Shape shape,
    @Nullable String label,
    @NotNull Map<String, String> details,
    @Nullable String description,
    int rgb) {

  public static final int DEFAULT_RGB = 0xFFCF3F;

  public MapMarker {
    details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
  }

  public MapMarker(
      final @NotNull String id,
      final @NotNull String world,
      final @NotNull Shape shape,
      final @Nullable String label) {
    this(id, world, shape, label, Map.of(), null, DEFAULT_RGB);
  }

  public @Nullable String icon() {
    return this.shape instanceof final @NotNull Point point ? point.icon() : null;
  }

  public @NotNull MapMarker withRgb(final int rgb) {
    return new MapMarker(
        this.id, this.world, this.shape, this.label, this.details, this.description, rgb);
  }

  public @NotNull MapMarker withDetails(final @NotNull Map<String, String> details) {
    return new MapMarker(
        this.id, this.world, this.shape, this.label, details, this.description, this.rgb);
  }

  public @NotNull MapMarker withDescription(final @Nullable String description) {
    return new MapMarker(
        this.id, this.world, this.shape, this.label, this.details, description, this.rgb);
  }

  public sealed interface Shape permits Point, Line, Area {}

  public record Point(@NotNull Vec3 position, @Nullable String icon) implements Shape {}

  public record Line(@NotNull List<Vec3> points, boolean smooth) implements Shape {

    public Line {
      points = List.copyOf(points);
    }
  }

  public record Area(
      @NotNull List<Vec3> outline,
      @NotNull List<List<Vec3>> holes,
      double minY,
      double maxY,
      boolean hollow)
      implements Shape {

    public Area {
      outline = List.copyOf(outline);
      holes = holes.stream().map(List::copyOf).toList();
    }

    public Area(final @NotNull List<Vec3> outline, final double minY, final double maxY) {
      this(outline, List.of(), minY, maxY, false);
    }

    public static @NotNull Area box(
        final double minX,
        final double minY,
        final double minZ,
        final double maxX,
        final double maxY,
        final double maxZ) {
      return new Area(
          List.of(
              new Vec3(minX, 0, minZ),
              new Vec3(maxX, 0, minZ),
              new Vec3(maxX, 0, maxZ),
              new Vec3(minX, 0, maxZ)),
          minY,
          maxY);
    }
  }
}
