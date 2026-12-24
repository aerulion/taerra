package net.aerulion.taerra.integration;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.TownySettings;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.region.RegionShapes;
import net.aerulion.taerra.util.HexColors;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class TownyTowns {

  public static final @NotNull String LAYER = TaerraConfig.TOWNY_LAYER;

  private static final long SYNC_INTERVAL_TICKS = 200L;

  private static final int TOWN = 0x3C8DDE;

  private TownyTowns() {
    super();
  }

  public static @NotNull BukkitTask start(
      final @NotNull Plugin plugin,
      final @NotNull MapLayers layers,
      final @NotNull TaerraConfig config,
      final boolean shownByDefault,
      final boolean privateSpawns) {
    final @NotNull MapLayer layer = layers.layer(LAYER, "Towny Towns", shownByDefault);
    return Bukkit.getScheduler()
        .runTaskTimerAsynchronously(
            plugin, () -> layer.setAll(towns(config, privateSpawns)), 20L, SYNC_INTERVAL_TICKS);
  }

  private static @NotNull List<MapMarker> towns(
      final @NotNull TaerraConfig config, final boolean privateSpawns) {
    final int size = TownySettings.getTownBlockSize();
    final @NotNull List<MapMarker> markers = new ArrayList<>();
    for (final @NotNull Town town : TownyAPI.getInstance().getTowns()) {
      final @NotNull Map<World, Set<Long>> blocks = new HashMap<>();
      for (final @NotNull TownBlock block : town.getTownBlocks()) {
        final @Nullable World world = block.getWorld().getBukkitWorld();
        if (world != null && config.worldEnabled(PaperWorlds.id(world))) {
          blocks
              .computeIfAbsent(world, _ -> new HashSet<>())
              .add(ChunkCoordinate.key(block.getX(), block.getZ()));
        }
      }
      final int color = color(town);
      final @NotNull Map<String, String> details = details(town);
      blocks.forEach((world, keys) -> {
        for (final @NotNull Set<Long> area : RegionShapes.areas(keys)) {
          final long first = area.stream().mapToLong(Long::longValue).min().orElseThrow();
          final @NotNull List<List<Vec3>> rings =
              RegionShapes.rings(area).stream()
                  .map(ring ->
                      ring.stream()
                          .map(corner -> new Vec3(corner[0] * size, 0, corner[1] * size))
                          .toList())
                  .toList();
          markers.add(
              new MapMarker(
                      PaperWorlds.id(world) + "/" + town.getUUID() + "/" + first,
                      PaperWorlds.id(world),
                      new MapMarker.Area(
                          rings.getFirst(),
                          rings.subList(1, rings.size()),
                          world.getMinHeight(),
                          world.getMaxHeight(),
                          false),
                      town.getName())
                  .withRgb(color)
                  .withDetails(details));
        }
      });
      final @Nullable Location spawn =
          privateSpawns || town.isPublic() ? town.getSpawnOrNull() : null;
      if (spawn != null
          && spawn.isWorldLoaded()
          && config.worldEnabled(PaperWorlds.id(spawn.getWorld()))) {
        markers.add(
            new MapMarker(
                    PaperWorlds.id(spawn.getWorld()) + "/" + town.getUUID() + "/spawn",
                    PaperWorlds.id(spawn.getWorld()),
                    new MapMarker.Point(
                        new Vec3(spawn.getBlockX() + .5, spawn.getBlockY(), spawn.getBlockZ() + .5),
                        null),
                    town.getName())
                .withRgb(color)
                .withDetails(details));
      }
    }
    return markers;
  }

  private static int color(final @NotNull Town town) {
    return HexColors.parseRgb(town.getMapColorHexCode()).orElse(TOWN);
  }

  private static @NotNull Map<String, String> details(final @NotNull Town town) {
    final @NotNull Map<String, String> details = new LinkedHashMap<>();
    final @Nullable Resident mayor = town.getMayor();
    if (mayor != null) {
      details.put("mayor", mayor.getName());
    }
    final @Nullable Nation nation = town.getNationOrNull();
    if (nation != null) {
      details.put("nation", nation.getName());
    }
    details.put("residents", Integer.toString(town.getNumResidents()));
    return details;
  }
}
