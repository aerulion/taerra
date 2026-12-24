package net.aerulion.taerra.api.marker;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.aerulion.taerra.api.Position;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record LineMarkerImpl(
    @NotNull String id,
    @NotNull String world,
    @NotNull List<Position> points,
    boolean smooth,
    @Nullable String label,
    @NotNull Map<String, String> details,
    @Nullable String description,
    int color)
    implements LineMarker {

  LineMarkerImpl {
    Objects.requireNonNull(id, "id");
    MarkerArguments.key(world);
    points = MarkerArguments.copy(points, 2, "A line");
    details = MarkerArguments.orderedCopy(details);
    color &= 0xFFFFFF;
  }

  @Override
  public @NotNull LineMarker smoothed() {
    return new LineMarkerImpl(
        this.id,
        this.world,
        this.points,
        true,
        this.label,
        this.details,
        this.description,
        this.color);
  }

  @Override
  public @NotNull LineMarker withColor(final int color) {
    return new LineMarkerImpl(
        this.id,
        this.world,
        this.points,
        this.smooth,
        this.label,
        this.details,
        this.description,
        color);
  }

  @Override
  public @NotNull LineMarker withDetails(final @NotNull Map<String, String> details) {
    return new LineMarkerImpl(
        this.id,
        this.world,
        this.points,
        this.smooth,
        this.label,
        details,
        this.description,
        this.color);
  }

  @Override
  public @NotNull LineMarker withDescription(final @Nullable String description) {
    return new LineMarkerImpl(
        this.id,
        this.world,
        this.points,
        this.smooth,
        this.label,
        this.details,
        description,
        this.color);
  }
}
