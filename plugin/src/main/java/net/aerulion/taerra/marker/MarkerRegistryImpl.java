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
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MarkerRegistryImpl implements MarkerRegistry, Listener {

  private final @NotNull Plugin plugin;
  private final @NotNull MapLayers layers;
  private final @NotNull Map<Object, Plugin> owners = new WeakHashMap<>();

  public MarkerRegistryImpl(final @NotNull Plugin plugin, final @NotNull MapLayers layers) {
    super();
    this.plugin = plugin;
    this.layers = layers;
  }

  private synchronized @NotNull Plugin owner(final @NotNull Object layer) {
    return this.owners.getOrDefault(layer, this.plugin);
  }

  private void claim(
      final @NotNull Object layer,
      final @NotNull String id,
      final @NotNull Plugin owner,
      final boolean created) {
    if (created) {
      this.owners.put(layer, owner);
    } else if (!owner(layer).equals(owner)) {
      throw new IllegalArgumentException(
          "The layer " + id + " belongs to " + owner(layer).getName());
    }
  }

  @Override
  public synchronized @NotNull MarkerLayer layer(
      final @NotNull Plugin owner,
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault) {
    final boolean created = this.layers.existingLayer(id) == null;
    final @NotNull MapLayer layer = this.layers.layer(id, label, shownByDefault);
    claim(layer, id, owner, created);
    return new Layer(owner, layer);
  }

  @Override
  public synchronized @NotNull PlayerMarkerLayer playerLayer(
      final @NotNull Plugin owner,
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault,
      final @NotNull Function<UUID, ? extends Collection<? extends Marker>> markers) {
    final boolean created =
        this.layers.playerLayers().stream().noneMatch(layer -> layer.id().equals(id));
    final @NotNull PlayerLayer layer =
        this.layers.playerLayer(
            id,
            label,
            shownByDefault,
            player -> {
              final @Nullable Collection<? extends Marker> provided = markers.apply(player);
              return provided == null ? null : provided.stream().map(PaperMarkers::core).toList();
            },
            owner::getLogger);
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

  @EventHandler
  public void onPluginDisable(final @NotNull PluginDisableEvent event) {
    removeLayers(event.getPlugin());
  }

  void removeLayers(final @NotNull Plugin owner) {
    this.layers.layers().stream()
        .filter(layer -> owner(layer).equals(owner))
        .forEach(layer -> removeLayer(layer.id()));
    this.layers.playerLayers().stream()
        .filter(layer -> owner(layer).equals(owner))
        .forEach(layer -> removeLayer(layer.id()));
  }

  private record Layer(@NotNull Plugin owner, @NotNull MapLayer layer) implements MarkerLayer {

    private static @Nullable Marker api(final @Nullable MapMarker marker) {
      return marker == null ? null : PaperMarkers.api(marker);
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
      this.layer.set(PaperMarkers.core(marker));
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
      return this.layer.markers().stream().map(PaperMarkers::api).toList();
    }

    @Override
    public void setAll(final @NotNull Collection<? extends Marker> markers) {
      this.layer.setAll(markers.stream().map(PaperMarkers::core).toList());
    }

    @Override
    public void clear() {
      this.layer.clear();
    }
  }

  private record PersonalLayer(@NotNull Plugin owner, @NotNull PlayerLayer layer)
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
