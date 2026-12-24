package net.aerulion.taerra.rendering.iso;

import it.unimi.dsi.fastutil.longs.LongCollection;
import java.util.List;
import java.util.function.LongPredicate;
import net.aerulion.taerra.model.TileCoordinate;
import net.aerulion.taerra.rendering.sample.ChunkColumnsSource;
import net.aerulion.taerra.rendering.tile.RenderedTile;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public sealed interface IsoTileService permits IsoTileServiceImpl {

  @NotNull
  List<TileCoordinate> invalidateChunk(
      @NotNull ServerLevel world, int chunkX, int chunkZ, @Nullable Integer blockY);

  @NotNull
  List<TileCoordinate> tilesCovering(
      @NotNull ServerLevel world,
      @NotNull List<TileCoordinate> topDownTiles,
      @NotNull ChunkColumnsSource source,
      @Nullable LongPredicate chunks);

  @NotNull
  List<TileCoordinate> tilesShowing(
      @NotNull ServerLevel world, @NotNull LongCollection chunks, boolean fromBottom);

  @NotNull
  List<RenderedTile> renderBatch(
      @NotNull ServerLevel world, @NotNull List<TileCoordinate> tileCoordinates) throws Exception;

  @NotNull
  IsoRenderStats stats();
}
