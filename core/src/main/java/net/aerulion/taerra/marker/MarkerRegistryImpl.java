package net.aerulion.taerra.marker;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.aerulion.taerra.api.marker.Marker;
import net.aerulion.taerra.api.marker.MarkerLayer;
import net.aerulion.taerra.api.marker.MarkerRegistry;
import net.aerulion.taerra.api.marker.PlayerMarkerLayer;
import net.aerulion.taerra.platform.Platform;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MarkerRegistryImpl implements MarkerRegistry {

  private static final @NotNull String TAERRA = "taerra";

  private final @NotNull Platform platform;
  private final @NotNull MapLayers layers;
  private final @NotNull Map<Object, String> owners = new WeakHashMap<>();

  public MarkerRegistryImpl(final @NotNull Platform platform, final @NotNull MapLayers layers) {
    super();
    this.platform = platform;
    this.layers = layers;
  }

  private synchronized @NotNull String owner(final @NotNull Object layer) {
    return this.owners.getOrDefault(layer, TAERRA);
  }

  private void claim(
      final @NotNull Object layer,
      final @NotNull String id,
      final @NotNull String owner,
      final boolean created) {
    if (created) {
      this.owners.put(layer, owner);
    } else if (!owner(layer).equals(owner)) {
      throw new IllegalArgumentException("The layer " + id + " belongs to " + owner(layer));
    }
  }

  @Override
  public synchronized @NotNull MarkerLayer layer(
      final @NotNull String name,
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault) {
    final @NotNull String owner = this.platform.owner(name);
    final boolean created = this.layers.existingLayer(id) == null;
    final @NotNull MapLayer layer = this.layers.layer(id, label, shownByDefault);
    claim(layer, id, owner, created);
    return new Layer(owner, layer);
  }

  @Override
  public synchronized @NotNull PlayerMarkerLayer playerLayer(
      final @NotNull String name,
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault,
      final @NotNull Function<UUID, ? extends Collection<? extends Marker>> markers) {
    final @NotNull String owner = this.platform.owner(name);
    final boolean created =
        this.layers.playerLayers().stream().noneMatch(layer -> layer.id().equals(id));
    final @NotNull PlayerLayer layer =
        this.layers.playerLayer(
            id,
            label,
            shownByDefault,
            player -> {
              final @Nullable Collection<? extends Marker> provided = markers.apply(player);
              return provided == null ? null : provided.stream().map(ApiMarkers::core).toList();
            },
            this.platform::logger);
    claim(layer, id, owner, created);
    return new PersonalLayer(owner, layer);
  }

  @Override
  public @Nullable MarkerLayer existingLayer(final @NotNull String id) {
    final @Nullable MapLayer layer = this.layers.existingLayer(id);
    return layer == null ? null : new Layer(owner(layer), layer);
  }

  @Override
  public @NotNull Collection<MarkerLayer> layers() {
    return this.layers.layers().stream()
        .<MarkerLayer>map(layer -> new Layer(owner(layer), layer))
        .toList();
  }

  @Override
  public void removeLayer(final @NotNull String id) {
    this.layers.removeLayer(id);
  }

  public void forget(final @NotNull String owner) {
    this.layers.layers().stream()
        .filter(layer -> owner(layer).equals(owner))
        .forEach(layer -> removeLayer(layer.id()));
    this.layers.playerLayers().stream()
        .filter(layer -> owner(layer).equals(owner))
        .forEach(layer -> removeLayer(layer.id()));
  }

  private record Layer(@NotNull String owner, @NotNull MapLayer layer) implements MarkerLayer {

    private static @Nullable Marker api(final @Nullable MapMarker marker) {
      return marker == null ? null : ApiMarkers.api(marker);
    }

    @Override
    public @NotNull String id() {
      return this.layer.id();
    }

    @Override
    public @NotNull String label() {
      return this.layer.label();
    }

    @Override
    public boolean shownByDefault() {
      return this.layer.shownByDefault();
    }

    @Override
    public void set(final @NotNull Marker marker) {
      this.layer.set(ApiMarkers.core(marker));
    }

    @Override
    public @Nullable Marker remove(final @NotNull String id) {
      return api(this.layer.remove(id));
    }

    @Override
    public @Nullable Marker get(final @NotNull String id) {
      return api(this.layer.get(id));
    }

    @Override
    public @NotNull Collection<Marker> markers() {
      return this.layer.markers().stream().map(ApiMarkers::api).toList();
    }

    @Override
    public void setAll(final @NotNull Collection<? extends Marker> markers) {
      this.layer.setAll(markers.stream().map(ApiMarkers::core).toList());
    }

    @Override
    public void clear() {
      this.layer.clear();
    }
  }

  private record PersonalLayer(@NotNull String owner, @NotNull PlayerLayer layer)
      implements PlayerMarkerLayer {

    @Override
    public @NotNull String id() {
      return this.layer.id();
    }

    @Override
    public @NotNull String label() {
      return this.layer.label();
    }

    @Override
    public boolean shownByDefault() {
      return this.layer.shownByDefault();
    }

    @Override
    public void refresh(final @NotNull UUID player) {
      this.layer.refresh(player);
    }
  }
}
