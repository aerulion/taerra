package net.aerulion.taerra.waypoint;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import net.aerulion.taerra.api.event.waypoint.WaypointChangeEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointCreateEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointDeleteEvent;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.marker.ApiMarkers;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.AtomicFiles;
import net.aerulion.taerra.util.HexColors;
import net.aerulion.taerra.util.Keys;
import net.aerulion.taerra.yaml.YamlFile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WaypointsImpl implements Waypoints {

  private static final int DEFAULT_RGB = 0x4FA3E0;

  private final @NotNull Platform platform;
  private final @NotNull EventsImpl events;
  private final @NotNull MapLayers registry;
  private final @NotNull TaerraConfig config;
  private final @NotNull MapLayer layer;
  private final @NotNull File file;
  private final @NotNull Set<String> hiddenGroups = new HashSet<>();

  public WaypointsImpl(
      final @NotNull Platform platform,
      final @NotNull EventsImpl events,
      final @NotNull MapLayers registry,
      final @NotNull TaerraConfig config) {
    super();
    this.platform = platform;
    this.events = events;
    this.registry = registry;
    this.config = config;
    this.layer = registry.layer(LAYER, "Waypoints");
    this.file = new File(platform.dataFolder(), "waypoints.yml");
  }

  private static @NotNull String id(final @NotNull String name) {
    return Waypoints.markerId(name);
  }

  private static @NotNull List<MapMarker> placed(final @NotNull MapLayer waypointLayer) {
    return waypointLayer.markers().stream()
        .filter(marker -> marker.id().startsWith(PLACED))
        .toList();
  }

  private static @Nullable List<Vec3> points(final @Nullable Object value) {
    if (!(value instanceof final @NotNull List<?> list)) {
      return null;
    }
    final @NotNull List<Vec3> points = new ArrayList<>();
    for (final @Nullable Object item : list) {
      if (!(item instanceof final @NotNull List<?> point)
          || point.size() != 3
          || !(point.get(0) instanceof final @NotNull Number x)
          || !(point.get(1) instanceof final @NotNull Number y)
          || !(point.get(2) instanceof final @NotNull Number z)) {
        return null;
      }
      points.add(new Vec3(x.doubleValue(), y.doubleValue(), z.doubleValue()));
    }
    return points;
  }

  private static @Nullable MapMarker.Shape shape(final @NotNull Map<?, ?> entry) {
    final @Nullable List<Vec3> points = points(entry.get("points"));
    return switch (String.valueOf(entry.get("type"))) {
      case "area" ->
          points == null
                  || points.size() < 3
                  || !(entry.get("min-y") instanceof final @NotNull Number minY)
                  || !(entry.get("max-y") instanceof final @NotNull Number maxY)
              ? null
              : new MapMarker.Area(points, minY.doubleValue(), maxY.doubleValue());
      case "line" ->
          points == null || points.size() < 2
              ? null
              : new MapMarker.Line(points, Boolean.TRUE.equals(entry.get("smooth")));
      default ->
          !(entry.get("x") instanceof final @NotNull Number x)
                  || !(entry.get("y") instanceof final @NotNull Number y)
                  || !(entry.get("z") instanceof final @NotNull Number z)
              ? null
              : new MapMarker.Point(
                  new Vec3(x.doubleValue(), y.doubleValue(), z.doubleValue()),
                  entry.get("icon") instanceof final @NotNull String icon ? Keys.of(icon) : null);
    };
  }

  static @Nullable MapMarker read(final @NotNull Map<?, ?> entry, final @NotNull String prefix) {
    final @Nullable String world = Keys.of(String.valueOf(entry.get("world")));
    final @Nullable MapMarker.Shape shape = shape(entry);
    if (world == null
        || shape == null
        || !(entry.get("name") instanceof final @NotNull String name)) {
      return null;
    }
    return new MapMarker(
        prefix + name.toLowerCase(Locale.ROOT),
        world,
        shape,
        name,
        Map.of(),
        entry.get("description") instanceof final @NotNull String description ? description : null,
        HexColors.parseRgb(String.valueOf(entry.get("color"))).orElse(DEFAULT_RGB));
  }

  static @NotNull Map<String, Object> entry(final @NotNull MapMarker marker) {
    final @NotNull Map<String, Object> entry = new HashMap<>();
    entry.put("name", marker.label());
    entry.put("world", marker.world());
    switch (marker.shape()) {
      case final @NotNull MapMarker.Point point -> {
        entry.put("x", point.position().x());
        entry.put("y", point.position().y());
        entry.put("z", point.position().z());
        if (point.icon() != null) {
          entry.put("icon", point.icon());
        }
      }
      case final @NotNull MapMarker.Area area -> {
        entry.put("type", "area");
        entry.put("points", write(area.outline()));
        entry.put("min-y", area.minY());
        entry.put("max-y", area.maxY());
      }
      case final @NotNull MapMarker.Line line -> {
        entry.put("type", "line");
        entry.put("points", write(line.points()));
        entry.put("smooth", line.smooth());
      }
    }
    entry.put("color", HexColors.format(marker.rgb()));
    if (marker.description() != null) {
      entry.put("description", marker.description());
    }
    return entry;
  }

  private static @NotNull List<List<Double>> write(final @NotNull List<Vec3> points) {
    return points.stream().map(point -> List.of(point.x(), point.y(), point.z())).toList();
  }

  @Override
  public void load() {
    final @NotNull YamlFile yaml = YamlFile.load(this.file);
    this.hiddenGroups.addAll(yaml.getStringList("hidden-groups"));
    for (final @NotNull Map<?, ?> entry : yaml.getMapList("waypoints")) {
      final @Nullable MapMarker marker = read(entry, PLACED);
      if (marker == null) {
        this.platform.logger().warning("Skipping a malformed waypoint in waypoints.yml: " + entry);
        continue;
      }
      layer(entry.get("group") instanceof final @NotNull String group ? group : null).set(marker);
    }
    List.copyOf(this.config.privateLayers()).stream()
        .filter(id -> id.startsWith(GROUP_LAYER) && this.registry.existingLayer(id) == null)
        .forEach(id -> this.config.setLayerPrivate(id, false));
  }

  @Override
  public synchronized void add(
      final @NotNull String name,
      final @NotNull String world,
      final @NotNull BlockPos at,
      final int rgb) {
    final @Nullable Runnable event = place(new Waypoint(name, world, at, rgb, null, group(name)));
    save();
    fire(event);
  }

  @Override
  public synchronized void add(final @NotNull MapMarker marker, final @Nullable String group) {
    final @Nullable Runnable event = place(marker, group);
    save();
    fire(event);
  }

  @Override
  public synchronized void hideByDefault(final @NotNull String group) {
    final @Nullable String id = Waypoints.groupLayerId(group);
    if (id != null && this.registry.existingLayer(id) == null) {
      this.hiddenGroups.add(id);
    }
  }

  @Override
  public synchronized void addAll(final @NotNull Collection<Waypoint> waypoints) {
    final @NotNull List<Runnable> events = new ArrayList<>();
    for (final @NotNull Waypoint waypoint : waypoints) {
      events.add(place(waypoint));
    }
    save();
    events.forEach(this::fire);
  }

  @Override
  public synchronized boolean remove(final @NotNull String name) {
    final @NotNull List<MapMarker> removed = new ArrayList<>();
    for (final @NotNull MapLayer waypointLayer : layers()) {
      final @Nullable MapMarker marker = waypointLayer.remove(id(name));
      if (marker != null) {
        removed.add(marker);
        dropIfEmpty(waypointLayer);
      }
    }
    if (removed.isEmpty()) {
      return false;
    }
    save();
    removed.forEach(
        marker -> this.events.fire(new WaypointDeleteEvent(ApiMarkers.api(marker), null)));
    return true;
  }

  @Override
  public synchronized @Nullable String layerOf(final @NotNull String name) {
    return layers().stream()
        .filter(waypointLayer -> waypointLayer.get(id(name)) != null)
        .map(MapLayer::id)
        .findFirst()
        .orElse(null);
  }

  @Override
  public @NotNull List<String> names() {
    return all().stream().map(MapMarker::label).toList();
  }

  @Override
  public @NotNull List<MapMarker> all() {
    return layers().stream().flatMap(waypointLayer -> placed(waypointLayer).stream()).toList();
  }

  @Override
  public @NotNull List<Group> groups() {
    return layers().stream()
        .filter(waypointLayer -> waypointLayer != this.layer)
        .map(waypointLayer -> new Group(waypointLayer.id(), waypointLayer.label()))
        .toList();
  }

  private @Nullable Runnable place(final @NotNull Waypoint waypoint) {
    return place(
        new MapMarker(
                id(waypoint.name()),
                waypoint.world(),
                new MapMarker.Point(Vec3.atBottomCenterOf(waypoint.at()), waypoint.icon()),
                waypoint.name())
            .withRgb(waypoint.rgb()),
        waypoint.group());
  }

  private @Nullable Runnable place(final @NotNull MapMarker marker, final @Nullable String group) {
    final @Nullable MapMarker previous =
        layers().stream()
            .map(waypointLayer -> waypointLayer.get(marker.id()))
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
    final @NotNull MapLayer target = layer(group);
    for (final @NotNull MapLayer waypointLayer : layers()) {
      if (waypointLayer != target) {
        waypointLayer.remove(marker.id());
        dropIfEmpty(waypointLayer);
      }
    }
    target.set(marker);
    return previous == null
        ? () -> this.events.fire(new WaypointCreateEvent(ApiMarkers.api(marker), null))
        : previous.equals(marker)
            ? null
            : () ->
                this.events.fire(
                    new WaypointChangeEvent(
                        ApiMarkers.api(previous), ApiMarkers.api(marker), null));
  }

  private void fire(final @Nullable Runnable event) {
    if (event != null) {
      event.run();
    }
  }

  private @Nullable String group(final @NotNull String name) {
    return layers().stream()
        .filter(waypointLayer -> waypointLayer != this.layer)
        .filter(waypointLayer -> waypointLayer.get(id(name)) != null)
        .map(MapLayer::label)
        .findFirst()
        .orElse(null);
  }

  private @NotNull MapLayer layer(final @Nullable String group) {
    final @Nullable String id = Waypoints.groupLayerId(group);
    return id == null
        ? this.layer
        : this.registry.layer(id, group.strip(), !this.hiddenGroups.contains(id));
  }

  private @NotNull List<MapLayer> layers() {
    return this.registry.layers().stream()
        .filter(waypointLayer ->
            waypointLayer.id().equals(LAYER) || waypointLayer.id().startsWith(GROUP_LAYER))
        .toList();
  }

  private void dropIfEmpty(final @NotNull MapLayer waypointLayer) {
    if (waypointLayer != this.layer && waypointLayer.markers().isEmpty()) {
      this.registry.removeLayer(waypointLayer.id());
      if (this.config.layerPrivate(waypointLayer.id())) {
        this.config.setLayerPrivate(waypointLayer.id(), false);
      }
    }
  }

  private void save() {
    final @NotNull List<Map<String, Object>> entries = new ArrayList<>();
    for (final @NotNull MapLayer waypointLayer : layers()) {
      for (final @NotNull MapMarker marker : placed(waypointLayer)) {
        final @NotNull Map<String, Object> entry = entry(marker);
        if (waypointLayer != this.layer) {
          entry.put("group", waypointLayer.label());
        }
        entries.add(entry);
      }
    }
    final @NotNull YamlFile yaml = new YamlFile();
    yaml.set("waypoints", entries);
    this.hiddenGroups.retainAll(layers().stream().map(MapLayer::id).toList());
    yaml.set("hidden-groups", this.hiddenGroups.stream().sorted().toList());
    try {
      AtomicFiles.write(this.file, yaml.saveToString().getBytes(StandardCharsets.UTF_8));
    } catch (final IOException e) {
      this.platform.logger().log(Level.SEVERE, "Failed to save waypoints.yml", e);
    }
  }
}
