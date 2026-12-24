package net.aerulion.taerra.rendering.source;

import java.util.Map;
import net.aerulion.taerra.model.ChunkCoordinate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LiveChunkSourceProvider implements ChunkSourceProvider {

  private final @NotNull Map<Long, ColumnSource> chunks;
  private final @NotNull ChunkSourceProvider fallback;

  public LiveChunkSourceProvider(
      final @NotNull Map<Long, ColumnSource> chunks, final @NotNull ChunkSourceProvider fallback) {
    super();
    this.chunks = chunks;
    this.fallback = fallback;
  }

  @Override
  public @Nullable ColumnSource sourceForChunk(final int chunkX, final int chunkZ) {
    final @Nullable ColumnSource chunk = this.chunks.get(ChunkCoordinate.key(chunkX, chunkZ));
    return chunk == null ? this.fallback.sourceForChunk(chunkX, chunkZ) : chunk;
  }
}
