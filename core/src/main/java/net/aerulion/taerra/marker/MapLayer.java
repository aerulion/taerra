package net.aerulion.taerra.marker;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MapLayer {

  private final @NotNull String id;
  private final @NotNull String label;
  private final boolean shownByDefault;
  private final @NotNull Map<String, MapMarker> markers = new ConcurrentHashMap<>();
  private final @NotNull Consumer<String> onChange;

  MapLayer(
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault,
      final @NotNull Consumer<String> onChange) {
    super();
    this.id = id;
    this.label = label;
    this.shownByDefault = shownByDefault;
    this.onChange = onChange;
  }

  public @NotNull String id() {
    return this.id;
  }

  public @NotNull String label() {
    return this.label;
  }

  public boolean shownByDefault() {
    return this.shownByDefault;
  }

  public void set(final @NotNull MapMarker marker) {
    final @Nullable MapMarker previous = this.markers.put(marker.id(), marker);
    if (!marker.equals(previous)) {
      changed(previous);
      this.onChange.accept(marker.world());
    }
  }

  public @Nullable MapMarker remove(final @NotNull String id) {
    final @Nullable MapMarker removed = this.markers.remove(id);
    changed(removed);
    return removed;
  }

  public @Nullable MapMarker get(final @NotNull String id) {
    return this.markers.get(id);
  }

  public @NotNull Collection<MapMarker> markers() {
    return List.copyOf(this.markers.values());
  }

  public synchronized void setAll(final @NotNull Collection<MapMarker> markers) {
    final @NotNull Map<String, MapMarker> next = new HashMap<>();
    for (final @NotNull MapMarker marker : markers) {
      next.put(marker.id(), marker);
    }
    for (final @NotNull String id : List.copyOf(this.markers.keySet())) {
      if (!next.containsKey(id)) {
        remove(id);
      }
    }
    next.values().forEach(this::set);
  }

  public void clear() {
    setAll(List.of());
  }

  private void changed(final @Nullable MapMarker marker) {
    if (marker != null) {
      this.onChange.accept(marker.world());
    }
  }
}
