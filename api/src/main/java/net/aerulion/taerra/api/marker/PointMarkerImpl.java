package net.aerulion.taerra.api.marker;

import java.util.Map;
import java.util.Objects;
import net.aerulion.taerra.api.Position;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record PointMarkerImpl(
    @NotNull String id,
    @NotNull String world,
    @NotNull Position position,
    @Nullable String label,
    @NotNull Map<String, String> details,
    @Nullable String description,
    int color,
    @Nullable String icon)
    implements PointMarker {

  PointMarkerImpl {
    Objects.requireNonNull(id, "id");
    MarkerArguments.key(world);
    Objects.requireNonNull(position, "position");
    if (icon != null) {
      MarkerArguments.key(icon);
    }
    details = MarkerArguments.orderedCopy(details);
    color &= 0xFFFFFF;
  }

  @Override
  public @NotNull PointMarker withColor(final int color) {
    return new PointMarkerImpl(
        this.id,
        this.world,
        this.position,
        this.label,
        this.details,
        this.description,
        color,
        this.icon);
  }

  @Override
  public @NotNull PointMarker withDetails(final @NotNull Map<String, String> details) {
    return new PointMarkerImpl(
        this.id,
        this.world,
        this.position,
        this.label,
        details,
        this.description,
        this.color,
        this.icon);
  }

  @Override
  public @NotNull PointMarker withDescription(final @Nullable String description) {
    return new PointMarkerImpl(
        this.id,
        this.world,
        this.position,
        this.label,
        this.details,
        description,
        this.color,
        this.icon);
  }

  @Override
  public @NotNull PointMarker withIcon(final @Nullable String icon) {
    return new PointMarkerImpl(
        this.id,
        this.world,
        this.position,
        this.label,
        this.details,
        this.description,
        this.color,
        icon);
  }
}
