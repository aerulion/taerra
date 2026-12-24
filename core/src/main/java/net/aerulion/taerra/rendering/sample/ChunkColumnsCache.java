package net.aerulion.taerra.rendering.sample;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Collection;
import net.aerulion.taerra.rendering.source.ChunkSourceProvider;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;

public sealed interface ChunkColumnsCache permits ChunkColumnsCacheImpl {

  long knownHeights(@NotNull String worldName, int chunkX, int chunkZ);

  long knownHeights(@NotNull String worldName, int chunkX, int chunkZ, boolean sky);

  int refreshChanged(@NotNull ServerLevel world, @NotNull LongSet regrounded) throws Exception;

  @NotNull
  LongSet groundDependents(@NotNull String worldName, @NotNull Collection<Long> chunks);

  @NotNull
  CachedChunkColumnsSource sourceFor(
      @NotNull ServerLevel world, @NotNull ChunkSourceProvider provider, @NotNull FogView view);

  void markChanged(@NotNull String worldName, int chunkX, int chunkZ);

  void forget(@NotNull String worldName, @NotNull Collection<Long> chunks, boolean terrain);

  void forgetWorld(@NotNull String worldName);

  long size();

  void resize(int maximumChunks);
}
