package net.aerulion.taerra.marker;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MapLayers {

  private final @NotNull Map<String, MapLayer> layers = new LinkedHashMap<>();
  private final @NotNull Map<String, PlayerLayer> playerLayers = new LinkedHashMap<>();
  private final @NotNull Set<Map.Entry<String, String>> changedLayers =
      ConcurrentHashMap.newKeySet();
  private final @NotNull Set<UUID> changedPlayers = ConcurrentHashMap.newKeySet();

  public MapLayers() {
    super();
  }

  public @NotNull MapLayer layer(final @NotNull String id, final @NotNull String label) {
    return layer(id, label, true);
  }

  public synchronized @NotNull MapLayer layer(
      final @NotNull String id, final @NotNull String label, final boolean shownByDefault) {
    if (this.playerLayers.containsKey(id)) {
      throw new IllegalArgumentException("The layer " + id + " is a player layer");
    }
    return this.layers.computeIfAbsent(
        id,
        key ->
            new MapLayer(
                key,
                label,
                shownByDefault,
                world -> this.changedLayers.add(Map.entry(world, key))));
  }

  public synchronized @NotNull PlayerLayer playerLayer(
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault,
      final @NotNull Function<UUID, ? extends Collection<MapMarker>> markers,
      final @NotNull Supplier<Logger> logger) {
    if (this.layers.containsKey(id)) {
      throw new IllegalArgumentException("The layer " + id + " is not a player layer");
    }
    return this.playerLayers.computeIfAbsent(
        id,
        key ->
            new PlayerLayer(key, label, shownByDefault, markers, this.changedPlayers::add, logger));
  }

  public synchronized @NotNull Collection<PlayerLayer> playerLayers() {
    return List.copyOf(this.playerLayers.values());
  }

  public synchronized @Nullable MapLayer existingLayer(final @NotNull String id) {
    return this.layers.get(id);
  }

  public synchronized @NotNull Collection<MapLayer> layers() {
    return List.copyOf(this.layers.values());
  }

  public void removeLayer(final @NotNull String id) {
    final @Nullable MapLayer removed;
    synchronized (this) {
      removed = this.layers.remove(id);
      this.playerLayers.remove(id);
    }
    if (removed != null) {
      removed.clear();
    }
  }

  public @NotNull Map<String, Set<String>> drainChangedLayers() {
    final @NotNull Set<Map.Entry<String, String>> drained = Set.copyOf(this.changedLayers);
    this.changedLayers.removeAll(drained);
    return drained.stream()
        .collect(
            Collectors.groupingBy(
                Map.Entry::getKey, Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
  }

  public @NotNull Set<UUID> drainChangedPlayers() {
    final @NotNull Set<UUID> drained = Set.copyOf(this.changedPlayers);
    this.changedPlayers.removeAll(drained);
    return drained;
  }
}
