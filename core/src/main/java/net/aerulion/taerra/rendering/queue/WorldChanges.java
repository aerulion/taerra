package net.aerulion.taerra.rendering.queue;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.model.MapView;
import net.aerulion.taerra.model.MapViews;
import net.aerulion.taerra.model.TileCoordinate;
import net.aerulion.taerra.model.TileGeometry;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.rendering.iso.IsoTileService;
import net.aerulion.taerra.rendering.sample.ChunkColumnsCache;
import net.aerulion.taerra.rendering.style.MapStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldChanges {

  private static final int HALO = 1;
  private static final int SHADOW_DISTANCE = MapStyle.TOP_DOWN_SHADOW_DISTANCE;

  private final @NotNull ChangeBuffer buffer;
  private final @NotNull ChunkColumnsCache columns;
  private final @NotNull TaerraConfig config;
  private final @NotNull IsoTileService isoTiles;
  private final @NotNull Predicate<? super ServerLevel> pregenerating;

  public WorldChanges(
      final @NotNull ChangeBuffer buffer,
      final @NotNull ChunkColumnsCache columns,
      final @NotNull TaerraConfig config,
      final @NotNull IsoTileService isoTiles,
      final @NotNull Predicate<? super ServerLevel> pregenerating) {
    super();
    this.buffer = buffer;
    this.columns = columns;
    this.config = config;
    this.isoTiles = isoTiles;
    this.pregenerating = pregenerating;
  }

  private static boolean isVisibleFromAbove(
      final @NotNull ServerLevel world, final int blockX, final int blockY, final int blockZ) {
    final @Nullable LevelChunk chunk = world.getChunkSource().getChunkNow(blockX >> 4, blockZ >> 4);
    return chunk != null
        && blockY >= chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX & 15, blockZ & 15);
  }

  private void collectColumn(
      final @NotNull Collection<? super TileCoordinate> tiles,
      final @NotNull String worldName,
      final int blockX,
      final int blockZ) {
    final int tileSize = TileGeometry.TILE_SIZE;

    final int minTileX = Math.floorDiv(blockX - HALO - SHADOW_DISTANCE, tileSize);
    final int maxTileX = Math.floorDiv(blockX + HALO, tileSize);
    final int minTileZ = Math.floorDiv(blockZ - HALO, tileSize);
    final int maxTileZ = Math.floorDiv(blockZ + HALO + SHADOW_DISTANCE, tileSize);

    for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
      for (int tileZ = minTileZ; tileZ <= maxTileZ; tileZ++) {
        tiles.add(TileCoordinate.topDown(worldName, 0, tileX, tileZ));
      }
    }
  }

  public void blocksChanged(
      final @NotNull ServerLevel world, final @NotNull Collection<BlockPos> blocks) {
    if (blocks.isEmpty()) {
      return;
    }
    final @NotNull String worldName = WorldKeys.id(world);
    if (!this.config.worldEnabled(worldName)) {
      return;
    }

    final @NotNull MapViews views = this.config.views(worldName);
    final @NotNull Set<TileCoordinate> tiles = new HashSet<>();
    final @NotNull Long2LongOpenHashMap spans = new Long2LongOpenHashMap();
    for (final @NotNull BlockPos block : blocks) {
      final long span = (long) block.getY() << 32 | block.getY() & 0xFFFFFFFFL;
      spans.mergeLong(
          ChunkCoordinate.key(block.getX() >> 4, block.getZ() >> 4),
          span,
          (kept, added) ->
              (long) Math.min((int) (kept >> 32), (int) (added >> 32)) << 32
                  | Math.max((int) kept, (int) added) & 0xFFFFFFFFL);
      if (views.shows(MapView.TOP_DOWN)
          && isVisibleFromAbove(world, block.getX(), block.getY(), block.getZ())) {
        collectColumn(tiles, worldName, block.getX(), block.getZ());
      }
    }
    for (final @NotNull Long2LongMap.Entry entry : spans.long2LongEntrySet()) {
      final int chunkX = ChunkCoordinate.keyX(entry.getLongKey());
      final int chunkZ = ChunkCoordinate.keyZ(entry.getLongKey());
      final int lowest = (int) (entry.getLongValue() >> 32);
      final int highest = (int) entry.getLongValue();
      if (views.shows(MapView.ISOMETRIC)) {
        tiles.addAll(this.isoTiles.invalidateChunk(world, chunkX, chunkZ, lowest));
        if (highest != lowest) {
          tiles.addAll(this.isoTiles.invalidateChunk(world, chunkX, chunkZ, highest));
        }
      }
      this.columns.markChanged(worldName, chunkX, chunkZ);
    }
    this.buffer.add(tiles);
  }

  public void boxChanged(
      final @NotNull ServerLevel world, final @NotNull BlockPos from, final @NotNull BlockPos to) {
    final @NotNull BoundingBox box = BoundingBox.fromCorners(from, to);
    final int lowest = Math.max(box.minY(), world.getMinY());
    final int highest = Math.min(box.maxY(), world.getMaxY());
    if (lowest > highest) {
      return;
    }
    for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
      for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
        final int maxX = Math.min(box.maxX(), (chunkX << 4) + 15);
        final int maxZ = Math.min(box.maxZ(), (chunkZ << 4) + 15);
        final @NotNull List<BlockPos> blocks = new ArrayList<>();
        for (int x = Math.max(box.minX(), chunkX << 4); x <= maxX; x++) {
          for (int z = Math.max(box.minZ(), chunkZ << 4); z <= maxZ; z++) {
            blocks.add(new BlockPos(x, highest, z));
            if (lowest != highest) {
              blocks.add(new BlockPos(x, lowest, z));
            }
          }
        }
        blocksChanged(world, blocks);
      }
    }
  }

  public void chunkGenerated(final @NotNull ServerLevel world, final int chunkX, final int chunkZ) {
    if (!this.config.worldEnabled(WorldKeys.id(world)) || this.pregenerating.test(world)) {
      return;
    }

    final @NotNull MapViews views = this.config.views(WorldKeys.id(world));
    final @NotNull Set<TileCoordinate> tiles = new HashSet<>();
    if (views.shows(MapView.ISOMETRIC)) {
      tiles.addAll(this.isoTiles.invalidateChunk(world, chunkX, chunkZ, null));
    }
    this.columns.markChanged(WorldKeys.id(world), chunkX, chunkZ);

    if (views.shows(MapView.TOP_DOWN)) {
      final int minBlockX = chunkX * 16;
      final int minBlockZ = chunkZ * 16;
      collectColumn(tiles, WorldKeys.id(world), minBlockX, minBlockZ);
      collectColumn(tiles, WorldKeys.id(world), minBlockX + 15, minBlockZ + 15);
    }
    this.buffer.add(tiles);
  }
}
