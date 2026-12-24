package net.aerulion.taerra.config;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.aerulion.taerra.limit.WorldLimits;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.region.MapRegions;
import net.aerulion.taerra.rendering.pipeline.TileGeneratorService;
import net.aerulion.taerra.rendering.queue.ChangeBuffer;
import net.aerulion.taerra.rendering.sample.ChunkColumnsCache;
import net.aerulion.taerra.storage.TileCache;
import net.aerulion.taerra.storage.TileStorage;
import net.aerulion.taerra.world.LoadedChunkMarkers;
import net.aerulion.taerra.world.SpawnMarkers;
import net.aerulion.taerra.world.WorldBorders;
import net.aerulion.taerra.yaml.YamlFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LiveSettings {

  private final @NotNull Platform platform;
  private final @NotNull MapLayers markers;
  private final @NotNull Integrations integrations;
  private final @NotNull TaerraConfig config;
  private final @NotNull WorldLimits limits;
  private final @NotNull MapRegions regions;
  private final @NotNull TileGeneratorService generator;
  private final @NotNull TileCache tileCache;
  private final @NotNull TileStorage tileStorage;
  private final @NotNull ChunkColumnsCache columnsCache;
  private final @NotNull ChangeBuffer changes;
  private final @NotNull Runnable restartWeb;
  private final @NotNull Runnable refreshMarkers;
  private final @NotNull Runnable webChanged;
  private final @NotNull Map<Layer, Platform.Task> layers = new HashMap<>();

  public LiveSettings(
      final @NotNull Platform platform,
      final @NotNull MapLayers markers,
      final @NotNull Integrations integrations,
      final @NotNull TaerraConfig config,
      final @NotNull WorldLimits limits,
      final @NotNull MapRegions regions,
      final @NotNull TileGeneratorService generator,
      final @NotNull TileCache tileCache,
      final @NotNull TileStorage tileStorage,
      final @NotNull ChunkColumnsCache columnsCache,
      final @NotNull ChangeBuffer changes,
      final @NotNull Runnable restartWeb,
      final @NotNull Runnable refreshMarkers,
      final @NotNull Runnable webChanged) {
    super();
    this.platform = platform;
    this.markers = markers;
    this.integrations = integrations;
    this.config = config;
    this.limits = limits;
    this.regions = regions;
    this.generator = generator;
    this.tileCache = tileCache;
    this.tileStorage = tileStorage;
    this.columnsCache = columnsCache;
    this.changes = changes;
    this.restartWeb = restartWeb;
    this.refreshMarkers = refreshMarkers;
    this.webChanged = webChanged;
  }

  public void startLayers() {
    for (final @NotNull Layer layer : Layer.values()) {
      restart(layer);
    }
  }

  static @Nullable Reaction reaction(final @NotNull String key) {
    return switch (key) {
      case "rendering.render-threads" -> Reaction.RENDER_THREADS;
      case "rendering.update-interval" -> Reaction.UPDATE_INTERVAL;
      case "cache.max-tiles" -> Reaction.TILE_CACHE;
      case "cache.max-chunks" -> Reaction.CHUNK_CACHE;
      case "join-hint.interval-days", "web.session-days" -> Reaction.READ_ON_USE;
      default -> {
        if (layer(key) != null) {
          yield Reaction.MARKER_LAYER;
        }
        if (ConfigEditor.effect(key) == ConfigEditor.Effect.WEB_RESTARTED) {
          yield Reaction.RESTART_WEB;
        }
        if (key.startsWith("web.")) {
          yield Reaction.WEB_CHANGED;
        }
        yield key.startsWith(ConfigEditor.STORAGE) ? Reaction.STORAGE_MOVE : null;
      }
    };
  }

  private static @Nullable Layer layer(final @NotNull String key) {
    for (final @NotNull Layer layer : Layer.values()) {
      if (key.startsWith("markers." + layer.setting + ".")) {
        return layer;
      }
    }
    return null;
  }

  public void apply(final @NotNull Set<String> keys) {
    final @NotNull YamlFile file = this.config.platform().config();
    final @NotNull Set<Reaction> reactions = EnumSet.noneOf(Reaction.class);
    keys.stream().map(LiveSettings::reaction).filter(Objects::nonNull).forEach(reactions::add);
    if (reactions.contains(Reaction.RENDER_THREADS)) {
      this.generator.setThreads(TaerraConfig.renderThreads(file));
    }
    if (reactions.contains(Reaction.UPDATE_INTERVAL)) {
      this.changes.setInterval(TaerraConfig.updateInterval(file));
    }
    if (reactions.contains(Reaction.TILE_CACHE)) {
      this.tileCache.resize(TaerraConfig.maxCacheTiles(file));
      this.tileStorage.resize(TaerraConfig.maxCacheTiles(file));
    }
    if (reactions.contains(Reaction.CHUNK_CACHE)) {
      this.columnsCache.resize(TaerraConfig.maxCacheChunks(file));
    }
    final @NotNull Set<Layer> layers = EnumSet.noneOf(Layer.class);
    keys.stream().map(LiveSettings::layer).filter(Objects::nonNull).forEach(layers::add);
    layers.forEach(this::restart);
    if (!layers.isEmpty()) {
      this.refreshMarkers.run();
    }
    if (reactions.contains(Reaction.RESTART_WEB)) {
      this.restartWeb.run();
    } else if (reactions.contains(Reaction.WEB_CHANGED)) {
      this.webChanged.run();
    }
  }

  private void restart(final @NotNull Layer layer) {
    final @Nullable Platform.Task running = this.layers.remove(layer);
    if (running != null) {
      running.cancel();
      this.markers.removeLayer(layer.id);
    }
    final @NotNull YamlFile file = this.config.platform().config();
    if (!file.getBoolean("markers." + layer.setting + ".enabled", layer.enabled)) {
      return;
    }
    final boolean shown =
        file.getBoolean("markers." + layer.setting + ".shown-by-default", layer.shown);
    final @Nullable Platform.Task task =
        switch (layer) {
          case SPAWN -> SpawnMarkers.start(this.platform, this.markers, this.config, shown);
          case WORLDBORDER ->
              WorldBorders.start(
                  this.platform, this.markers, this.config, this.integrations::borders, shown);
          case LOADED_CHUNKS ->
              LoadedChunkMarkers.start(
                  this.platform, this.markers, this.config, this.limits, this.regions, shown);
          case WORLDGUARD, TOWNY, GRIEFPREVENTION, PLOTSQUARED ->
              this.integrations.start(layer, shown);
        };
    if (task != null) {
      this.layers.put(layer, task);
    }
  }

  enum Reaction {
    RENDER_THREADS,
    UPDATE_INTERVAL,
    TILE_CACHE,
    CHUNK_CACHE,
    MARKER_LAYER,
    RESTART_WEB,
    WEB_CHANGED,
    STORAGE_MOVE,
    READ_ON_USE
  }

  public interface Integrations {

    @Nullable
    Platform.Task start(@NotNull Layer layer, boolean shown);

    @NotNull
    Collection<MapMarker> borders();
  }

  public enum Layer {
    SPAWN("spawn", "spawn", true, true),
    WORLDGUARD("worldguard", "worldguard", false, false),
    TOWNY("towny", "towny", true, true),
    GRIEFPREVENTION("griefprevention", "griefprevention", false, false),
    PLOTSQUARED("plotsquared", "plotsquared", true, true),
    WORLDBORDER("worldborder", "worldborder", true, true),
    LOADED_CHUNKS("loaded-chunks", "chunks", false, false);

    private final @NotNull String setting;
    private final @NotNull String id;
    private final boolean enabled;
    private final boolean shown;

    Layer(
        final @NotNull String setting,
        final @NotNull String id,
        final boolean enabled,
        final boolean shown) {
      this.setting = setting;
      this.id = id;
      this.enabled = enabled;
      this.shown = shown;
    }
  }
}
