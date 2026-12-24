package net.aerulion.taerra.waypoint;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.aerulion.taerra.api.event.waypoint.WaypointChangeEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointCreateEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointDeleteEvent;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.marker.ApiMarkers;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.marker.PlayerLayer;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.player.PlayerFiles;
import net.aerulion.taerra.util.Keys;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PersonalWaypoints {

  public static final String LAYER = "personal";
  public static final int MAX = 100;
  private static final String PREFIX = "personal:";
  private static final int DEATH_RGB = 0xE34A4A;

  private final @NotNull Platform platform;
  private final @NotNull EventsImpl events;
  private final @NotNull PlayerFiles files;
  private final @NotNull PlayerLayer layer;

  public PersonalWaypoints(
      final @NotNull Platform platform,
      final @NotNull EventsImpl events,
      final @NotNull MapLayers registry,
      final @NotNull PlayerFiles files) {
    super();
    this.platform = platform;
    this.events = events;
    this.files = files;
    this.layer = registry.playerLayer(LAYER, "My waypoints", true, this::markers, platform::logger);
  }

  public static @NotNull String markerId(final @NotNull String name) {
    return PREFIX + name.toLowerCase(Locale.ROOT);
  }

  public @NotNull List<MapMarker> markers(final @NotNull UUID player) {
    return all(player).stream().filter(saved -> !saved.hidden()).map(Saved::marker).toList();
  }

  public @NotNull List<Saved> all(final @NotNull UUID player) {
    return this.files.get(player).waypoints();
  }

  public static @NotNull List<Saved> read(final @NotNull List<Map<?, ?>> entries) {
    return entries.stream()
        .map(entry -> {
          final @Nullable MapMarker marker = WaypointsImpl.read(entry, PREFIX);
          return marker == null
              ? null
              : new Saved(marker, Boolean.TRUE.equals(entry.get("hidden")));
        })
        .filter(Objects::nonNull)
        .toList();
  }

  public synchronized @NotNull Result save(
      final @NotNull UUID player,
      final @NotNull MapMarker marker,
      final @Nullable String previous) {
    final @NotNull List<Saved> saved = new ArrayList<>(all(player));
    final boolean hidden =
        previous != null
            && saved.stream()
                .anyMatch(
                    known -> known.marker().id().equals(markerId(previous)) && known.hidden());
    if (previous != null) {
      saved.removeIf(known -> known.marker().id().equals(markerId(previous)));
    }
    if (saved.stream().anyMatch(known -> known.marker().id().equals(marker.id()))) {
      return Result.TAKEN;
    }
    if (saved.size() >= MAX) {
      return Result.FULL;
    }
    saved.add(new Saved(marker, hidden));
    return write(player, saved) ? Result.SAVED : Result.FAILED;
  }

  public synchronized @NotNull Result replace(
      final @NotNull UUID player,
      final @NotNull MapMarker marker,
      final @NotNull Collection<String> previous) {
    final @NotNull Set<String> ids = new HashSet<>();
    previous.forEach(name -> ids.add(markerId(name)));
    final @NotNull List<Saved> saved = new ArrayList<>(all(player));
    final boolean hidden =
        saved.stream().anyMatch(known -> ids.contains(known.marker().id()) && known.hidden());
    saved.removeIf(known -> ids.contains(known.marker().id()));
    if (saved.size() >= MAX) {
      return Result.FULL;
    }
    saved.add(new Saved(marker, hidden));
    return write(player, saved) ? Result.SAVED : Result.FAILED;
  }

  public void died(
      final @NotNull UUID player,
      final @NotNull ServerLevel level,
      final @NotNull BlockPos at,
      final @NotNull String name,
      final @NotNull Collection<String> previous) {
    final @NotNull MapMarker marker =
        new MapMarker(
                markerId(name),
                WorldKeys.id(level),
                new MapMarker.Point(
                    Vec3.atBottomCenterOf(
                        at.atY(Math.clamp(at.getY(), level.getMinY(), level.getMaxY()))),
                    Keys.builtInIcon("death")),
                name)
            .withRgb(DEATH_RGB);
    this.platform.runAsync(() -> replace(player, marker, previous));
  }

  public synchronized boolean remove(final @NotNull UUID player, final @NotNull String name) {
    final @NotNull List<Saved> saved = new ArrayList<>(all(player));
    return saved.removeIf(known -> known.marker().id().equals(markerId(name)))
        && write(player, saved);
  }

  public synchronized int setHidden(
      final @NotNull UUID player, final @NotNull Collection<String> names, final boolean hidden) {
    final @NotNull Set<String> ids = new HashSet<>();
    names.forEach(name -> ids.add(markerId(name)));
    int changed = 0;
    final @NotNull List<Saved> saved = new ArrayList<>();
    for (final @NotNull Saved known : all(player)) {
      if (ids.contains(known.marker().id()) && known.hidden() != hidden) {
        saved.add(new Saved(known.marker(), hidden));
        changed++;
      } else {
        saved.add(known);
      }
    }
    return changed > 0 && !write(player, saved) ? 0 : changed;
  }

  public synchronized @Nullable Imported importAll(
      final @NotNull UUID player, final @NotNull List<Saved> incoming, final boolean replace) {
    final @NotNull List<Saved> saved = new ArrayList<>(replace ? List.of() : all(player));
    final @NotNull Map<String, Saved> known = new HashMap<>();
    saved.forEach(entry -> known.put(entry.marker().id(), entry));
    int added = 0;
    int taken = 0;
    int full = 0;
    for (final @NotNull Saved entry : incoming) {
      if (known.containsKey(entry.marker().id())) {
        taken++;
      } else if (saved.size() >= MAX) {
        full++;
      } else {
        saved.add(entry);
        known.put(entry.marker().id(), entry);
        added++;
      }
    }
    return (added > 0 || replace) && !write(player, saved)
        ? null
        : new Imported(added, taken, full);
  }

  private boolean write(final @NotNull UUID player, final @NotNull List<Saved> saved) {
    final @NotNull Map<String, MapMarker> before = new HashMap<>();
    all(player).forEach(known -> before.put(known.marker().id(), known.marker()));
    if (!this.files.updateNow(player, data -> data.withWaypoints(saved))) {
      return false;
    }
    this.layer.refresh(player);
    final @NotNull Map<String, MapMarker> after = new LinkedHashMap<>();
    saved.forEach(now -> after.put(now.marker().id(), now.marker()));
    before.forEach((id, was) -> {
      if (!after.containsKey(id)) {
        this.events.fire(new WaypointDeleteEvent(ApiMarkers.api(was), player));
      }
    });
    after.forEach((id, now) -> {
      final @Nullable MapMarker was = before.get(id);
      if (was == null) {
        this.events.fire(new WaypointCreateEvent(ApiMarkers.api(now), player));
      } else if (!was.equals(now)) {
        this.events.fire(new WaypointChangeEvent(ApiMarkers.api(was), ApiMarkers.api(now), player));
      }
    });
    return true;
  }

  public static @NotNull List<Map<String, Object>> entries(final @NotNull List<Saved> saved) {
    return saved.stream()
        .map(entry -> {
          final @NotNull Map<String, Object> written = WaypointsImpl.entry(entry.marker());
          if (entry.hidden()) {
            written.put("hidden", true);
          }
          return written;
        })
        .toList();
  }

  public enum Result {
    SAVED,
    TAKEN,
    FULL,
    FAILED
  }

  public record Saved(@NotNull MapMarker marker, boolean hidden) {}

  public record Imported(int added, int taken, int full) {}
}
