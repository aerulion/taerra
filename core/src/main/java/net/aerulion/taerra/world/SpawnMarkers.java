package net.aerulion.taerra.world;

import java.util.ArrayList;
import java.util.List;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class SpawnMarkers {

  public static final @NotNull String LAYER = TaerraConfig.SPAWN_LAYER;

  private static final long SYNC_INTERVAL_TICKS = 20L;

  private SpawnMarkers() {
    super();
  }

  public static @NotNull Platform.Task start(
      final @NotNull Platform platform,
      final @NotNull MapLayers layers,
      final @NotNull TaerraConfig config,
      final boolean shownByDefault) {
    final @NotNull MapLayer layer = layers.layer(LAYER, "Spawn", shownByDefault);
    return platform.repeat(
        () -> layer.setAll(spawns(platform.server(), config)), 0L, SYNC_INTERVAL_TICKS);
  }

  private static @NotNull List<MapMarker> spawns(
      final @NotNull MinecraftServer server, final @NotNull TaerraConfig config) {
    final @NotNull List<MapMarker> spawns = new ArrayList<>();
    for (final @NotNull ServerLevel level : server.getAllLevels()) {
      final @NotNull String world = WorldKeys.id(level);
      if (config.worldEnabled(world)) {
        spawns.add(
            new MapMarker(
                world,
                world,
                new MapMarker.Point(
                    Vec3.atBottomCenterOf(level.getLevelData().getRespawnData().pos()), null),
                "Spawn"));
      }
    }
    return spawns;
  }
}
