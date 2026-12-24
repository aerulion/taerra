package net.aerulion.taerra.world;

import java.util.concurrent.CompletableFuture;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.rendering.sample.ColumnRunSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldPositions {

  private WorldPositions() {
    super();
  }

  public static @NotNull CompletableFuture<Integer> standingY(
      final @NotNull Platform platform,
      final @NotNull ServerLevel world,
      final int x,
      final @Nullable Integer y,
      final int z) {
    return y != null
        ? CompletableFuture.completedFuture(Math.clamp(y, world.getMinY(), world.getMaxY() + 1))
        : platform.loadChunk(world, x >> 4, z >> 4).thenApply(_ -> surfaceY(world, x, z));
  }

  public static @NotNull CompletableFuture<Integer> clearY(
      final @NotNull Platform platform,
      final @NotNull ServerLevel world,
      final int x,
      final @Nullable Integer y,
      final int z) {
    return platform
        .loadChunk(world, x >> 4, z >> 4)
        .thenApply(_ -> {
          if (y != null) {
            final int feet = Math.clamp(y, world.getMinY(), world.getMaxY() + 1);
            if (!solid(world, x, feet, z) && !solid(world, x, feet + 1, z)) {
              return feet;
            }
          }
          return surfaceY(world, x, z);
        });
  }

  private static boolean solid(
      final @NotNull ServerLevel world, final int x, final int y, final int z) {
    return world.getBlockState(new BlockPos(x, y, z)).is(BlockTags.BLOCKS_MOTION);
  }

  private static int surfaceY(final @NotNull ServerLevel world, final int x, final int z) {
    if (world.dimensionType().hasCeiling()) {
      for (int y = ColumnRunSampler.ceilingY(world); y > world.getMinY(); y--) {
        if (solid(world, x, y - 1, z) && !solid(world, x, y, z) && !solid(world, x, y + 1, z)) {
          return y;
        }
      }
    }
    return world.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
  }
}
