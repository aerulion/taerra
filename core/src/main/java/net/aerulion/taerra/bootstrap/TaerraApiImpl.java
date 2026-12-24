package net.aerulion.taerra.bootstrap;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.TaerraApi;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.icon.MarkerIconsImpl;
import net.aerulion.taerra.marker.MarkerRegistryImpl;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.player.NavigationImpl;
import net.aerulion.taerra.region.RegionsImpl;
import net.aerulion.taerra.rendering.queue.WorldChanges;
import net.aerulion.taerra.util.Keys;
import net.aerulion.taerra.util.MainThread;
import net.aerulion.taerra.waypoint.WaypointsApiImpl;
import net.aerulion.taerra.web.player.MapPlayersImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record TaerraApiImpl(
    @NotNull Platform platform,
    @NotNull EventsImpl events,
    @NotNull MarkerRegistryImpl markers,
    @NotNull MarkerIconsImpl icons,
    @NotNull RegionsImpl regions,
    @NotNull WaypointsApiImpl waypoints,
    @NotNull NavigationImpl navigation,
    @NotNull MapPlayersImpl players,
    @NotNull WebSettings web,
    @NotNull WorldChanges changes)
    implements TaerraApi {

  @Override
  public @NotNull String mapUrl() {
    return this.web.baseUrl();
  }

  @Override
  public @NotNull String mapUrl(final @NotNull String world) {
    return mapUrl() + "/#world=" + URLEncoder.encode(Keys.require(world), StandardCharsets.UTF_8);
  }

  @Override
  public @NotNull String mapUrl(final @NotNull String world, final @NotNull Position position) {
    return mapUrl(world)
        + "&x="
        + Mth.floor(position.x())
        + "&z="
        + Mth.floor(position.z())
        + "&y="
        + Mth.floor(position.y());
  }

  @Override
  public void blocksChanged(
      final @NotNull String world, final @NotNull Collection<Position> blocks) {
    final @NotNull List<BlockPos> changed =
        blocks.stream().map(at -> BlockPos.containing(at.x(), at.y(), at.z())).toList();
    inWorld(world, level -> this.changes.blocksChanged(level, changed));
  }

  @Override
  public void areaChanged(
      final @NotNull String world,
      final int x1,
      final int y1,
      final int z1,
      final int x2,
      final int y2,
      final int z2) {
    inWorld(
        world,
        level -> {
          final int lowest = Math.max(Math.min(y1, y2), level.getMinY());
          final int highest = Math.min(Math.max(y1, y2), level.getMaxY());
          if (lowest > highest) {
            return;
          }
          final @NotNull List<BlockPos> blocks = new ArrayList<>();
          for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
              blocks.add(new BlockPos(x, highest, z));
              if (lowest != highest) {
                blocks.add(new BlockPos(x, lowest, z));
              }
            }
          }
          this.changes.blocksChanged(level, blocks);
        });
  }

  private void inWorld(final @NotNull String world, final @NotNull Consumer<ServerLevel> task) {
    final @NotNull String key = Keys.require(world);
    MainThread.run(
        this.platform,
        () -> {
          final @Nullable ServerLevel level = WorldKeys.resolve(this.platform.server(), key);
          if (level != null) {
            task.accept(level);
          }
        });
  }

  void forget(final @NotNull String owner) {
    this.events.forget(owner);
    this.markers.forget(owner);
    this.icons.forget(owner);
    this.players.forget(owner);
  }
}
