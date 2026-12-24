package net.aerulion.taerra.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.limit.WorldLimits;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.model.WorldLimit;
import net.aerulion.taerra.platform.ChunkLoads;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.region.MapRegions;
import net.aerulion.taerra.region.RegionShapes;
import net.aerulion.taerra.web.player.PlayerMapPayloadSerializer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LoadedChunkMarkers {

  private static final long SYNC_INTERVAL_TICKS = 100L;

  private LoadedChunkMarkers() {
    super();
  }

  public static Platform.@NotNull Task start(
      final @NotNull Platform platform,
      final @NotNull MapLayers layers,
      final @NotNull TaerraConfig config,
      final @NotNull WorldLimits limits,
      final @NotNull MapRegions regions,
      final boolean shownByDefault) {
    final @NotNull MapLayer layer = layers.layer("chunks", "Loaded chunks", shownByDefault);
    return platform.repeat(
        () -> {
          final @NotNull List<MapMarker> markers = new ArrayList<>();
          for (final @NotNull ServerLevel world : platform.server().getAllLevels()) {
            if (config.worldEnabled(WorldKeys.id(world))) {
              markers.addAll(markers(platform, world, limits, regions));
            }
          }
          layer.setAll(markers);
        },
        20L,
        SYNC_INTERVAL_TICKS);
  }

  private static @NotNull List<MapMarker> markers(
      final @NotNull Platform platform,
      final @NotNull ServerLevel world,
      final @NotNull WorldLimits limits,
      final @NotNull MapRegions regions) {
    final @NotNull String worldName = WorldKeys.id(world);
    final @Nullable WorldLimit limit = limits.get(worldName);
    final @NotNull ChunkLoads loads = platform.chunkLoads(world);
    final @NotNull Map<Long, Level> levels = new HashMap<>();
    loads
        .chunks()
        .forEach((key, status) -> {
          final int x = ChunkCoordinate.keyX(key);
          final int z = ChunkCoordinate.keyZ(key);
          final @Nullable Level level = Level.of(status);
          if (level != null
              && regions.foggedAt(worldName, x, z) == null
              && (limit == null || limit.contains((x << 4) + 8, (z << 4) + 8))) {
            levels.put(key, level);
          }
        });
    if (levels.isEmpty()) {
      return List.of();
    }
    final @NotNull Set<Long> forced = new HashSet<>();
    for (final long chunk : world.getForceLoadedChunks()) {
      forced.add(ChunkCoordinate.key(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)));
    }
    final @NotNull Map<Long, List<ServerPlayer>> players = new HashMap<>();
    for (final @NotNull ServerPlayer player : world.players()) {
      if (!player.isSpectator()
          && PlayerMapPayloadSerializer.shouldIncludePlayer(platform, player)) {
        players
            .computeIfAbsent(
                ChunkCoordinate.key(player.getBlockX() >> 4, player.getBlockZ() >> 4),
                _ -> new ArrayList<>())
            .add(player);
      }
    }
    final @NotNull List<MapMarker> markers = new ArrayList<>();
    for (final @NotNull Level level : Level.values()) {
      final @NotNull Set<Long> reached = new HashSet<>();
      levels.forEach((key, at) -> {
        if (at.compareTo(level) <= 0) {
          reached.add(key);
        }
      });
      for (final @NotNull Set<Long> area : RegionShapes.areas(reached)) {
        final @NotNull Map<String, String> details =
            details(loads, level, area, levels, forced, players);
        final long id = area.stream().mapToLong(Long::longValue).min().orElseThrow();
        final @NotNull List<List<long[]>> rings = RegionShapes.rings(area);
        for (int i = 0; i < rings.size(); i++) {
          markers.add(
              new MapMarker(
                      worldName + "/" + level.key() + "/" + id + "/" + i,
                      worldName,
                      new MapMarker.Area(
                          rings.get(i).stream()
                              .map(corner -> new Vec3(corner[0] << 4, 0, corner[1] << 4))
                              .toList(),
                          List.of(),
                          63,
                          64,
                          true),
                      level.label + ", " + count(area.size(), "chunk"))
                  .withRgb(level.rgb)
                  .withDetails(details));
        }
      }
    }
    return markers;
  }

  private static @NotNull Map<String, String> details(
      final @NotNull ChunkLoads loads,
      final @NotNull Level level,
      final @NotNull Set<Long> area,
      final @NotNull Map<Long, Level> levels,
      final @NotNull Set<Long> forced,
      final @NotNull Map<Long, List<ServerPlayer>> players) {
    final @NotNull Map<Level, Integer> counts = new HashMap<>();
    int minX = Integer.MAX_VALUE;
    int minZ = Integer.MAX_VALUE;
    int maxX = Integer.MIN_VALUE;
    int maxZ = Integer.MIN_VALUE;
    int forcedCount = 0;
    final @NotNull Set<String> owners = new TreeSet<>();
    final @NotNull List<String> names = new ArrayList<>();
    int unlisted = 0;
    for (final long key : area) {
      counts.merge(levels.get(key), 1, Integer::sum);
      minX = Math.min(minX, ChunkCoordinate.keyX(key));
      minZ = Math.min(minZ, ChunkCoordinate.keyZ(key));
      maxX = Math.max(maxX, ChunkCoordinate.keyX(key));
      maxZ = Math.max(maxZ, ChunkCoordinate.keyZ(key));
      if (forced.contains(key)) {
        forcedCount++;
      }
      owners.addAll(loads.tickets().getOrDefault(key, Set.of()));
      for (final @NotNull ServerPlayer player : players.getOrDefault(key, List.of())) {
        if (player.allowsListing()) {
          names.add(player.getGameProfile().name());
        } else {
          unlisted++;
        }
      }
    }

    final @NotNull Map<String, String> details = new LinkedHashMap<>();
    details.put("level", level.key());
    details.put("chunks", String.valueOf(area.size()));
    for (final @NotNull Level shown : Level.values()) {
      if (shown.compareTo(level) <= 0 && counts.containsKey(shown)) {
        details.put(shown.key(), String.valueOf(counts.get(shown)));
      }
    }
    details.put("width", String.valueOf(maxX - minX + 1));
    details.put("depth", String.valueOf(maxZ - minZ + 1));
    details.put("minX", String.valueOf(minX << 4));
    details.put("maxX", String.valueOf((maxX << 4) + 15));
    details.put("minZ", String.valueOf(minZ << 4));
    details.put("maxZ", String.valueOf((maxZ << 4) + 15));
    if (!names.isEmpty()) {
      names.sort(String.CASE_INSENSITIVE_ORDER);
      details.put("players", String.join(", ", names));
    }
    if (unlisted > 0) {
      details.put("anonymous", String.valueOf(unlisted));
    }
    if (forcedCount > 0) {
      details.put("forced", String.valueOf(forcedCount));
    }
    if (!owners.isEmpty()) {
      details.put("tickets", String.join(", ", owners));
    }
    details.put("view", String.valueOf(loads.viewDistance()));
    details.put("simulation", String.valueOf(loads.simulationDistance()));
    return details;
  }

  private static @NotNull String count(final int count, final @NotNull String noun) {
    return count + " " + noun + (count == 1 ? "" : "s");
  }

  private enum Level {
    ENTITY_TICKING("Entity ticking", 0xFF4FD8),
    TICKING("Ticking", 0xFF8A1F),
    BORDER("Loaded", 0x2EE6E6);

    private final @NotNull String label;
    private final int rgb;

    Level(final @NotNull String label, final int rgb) {
      this.label = label;
      this.rgb = rgb;
    }

    private @NotNull String key() {
      return name().toLowerCase(Locale.ROOT);
    }

    private static @Nullable Level of(final @NotNull FullChunkStatus status) {
      return switch (status) {
        case ENTITY_TICKING -> ENTITY_TICKING;
        case BLOCK_TICKING -> TICKING;
        case FULL -> BORDER;
        case INACCESSIBLE -> null;
      };
    }
  }
}
