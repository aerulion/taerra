package net.aerulion.taerra.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.domains.DefaultDomain;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionType;
import com.sk89q.worldguard.util.profile.cache.ProfileCache;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapLayer;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.platform.PaperWorlds;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldGuardRegions {

  private static final long SYNC_INTERVAL_TICKS = 200L;

  private static final int UNCLAIMED = 0x52A535;
  private static final int CLAIMED = 0xE34A4A;

  private WorldGuardRegions() {
    super();
  }

  public static @NotNull BukkitTask start(
      final @NotNull Plugin plugin,
      final @NotNull MapLayers layers,
      final @NotNull TaerraConfig config,
      final boolean shownByDefault) {
    final @NotNull MapLayer layer =
        layers.layer("worldguard", "WorldGuard Regions", shownByDefault);
    return Bukkit.getScheduler()
        .runTaskTimerAsynchronously(
            plugin, () -> layer.setAll(regions(config)), 20L, SYNC_INTERVAL_TICKS);
  }

  private static @NotNull List<MapMarker> regions(final @NotNull TaerraConfig config) {
    final @NotNull ProfileCache profiles = WorldGuard.getInstance().getProfileCache();
    final @NotNull List<MapMarker> markers = new ArrayList<>();
    for (final @NotNull World world : Bukkit.getWorlds()) {
      if (!config.worldEnabled(PaperWorlds.id(world))) {
        continue;
      }
      final @Nullable RegionManager manager =
          WorldGuard.getInstance()
              .getPlatform()
              .getRegionContainer()
              .get(BukkitAdapter.adapt(world));
      if (manager == null) {
        continue;
      }
      for (final @NotNull ProtectedRegion region : manager.getRegions().values()) {
        if (region.getType() != RegionType.GLOBAL) {
          markers.add(marker(world, region, profiles));
        }
      }
    }
    return markers;
  }

  private static @NotNull MapMarker marker(
      final @NotNull World world,
      final @NotNull ProtectedRegion region,
      final @NotNull ProfileCache profiles) {
    final @NotNull BlockVector3 min = region.getMinimumPoint();
    final @NotNull BlockVector3 max = region.getMaximumPoint();
    final @NotNull String id = PaperWorlds.id(world) + "/" + region.getId();
    final MapMarker.@NotNull Area area =
        region.getType() == RegionType.CUBOID
            ? MapMarker.Area.box(min.x(), min.y(), min.z(), max.x() + 1, max.y() + 1, max.z() + 1)
            : new MapMarker.Area(
                region.getPoints().stream()
                    .map((BlockVector2 point) -> new Vec3(point.x() + .5, 0, point.z() + .5))
                    .toList(),
                min.y(),
                max.y() + 1);

    return new MapMarker(id, PaperWorlds.id(world), area, region.getId())
        .withRgb(region.getOwners().size() + region.getMembers().size() > 0 ? CLAIMED : UNCLAIMED)
        .withDetails(details(region, profiles));
  }

  private static @NotNull Map<String, String> details(
      final @NotNull ProtectedRegion region, final @NotNull ProfileCache profiles) {
    final @NotNull Map<String, String> details = new LinkedHashMap<>();
    put(details, "owners", region.getOwners(), profiles);
    put(details, "members", region.getMembers(), profiles);
    if (region.getPriority() != 0) {
      details.put("priority", Integer.toString(region.getPriority()));
    }
    return details;
  }

  private static void put(
      final @NotNull Map<String, String> details,
      final @NotNull String key,
      final @NotNull DefaultDomain domain,
      final @NotNull ProfileCache profiles) {
    if (domain.size() > 0) {
      details.put(key, domain.toUserFriendlyString(profiles));
    }
  }
}
