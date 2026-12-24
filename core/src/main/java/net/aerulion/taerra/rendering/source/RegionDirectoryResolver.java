package net.aerulion.taerra.rendering.source;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class RegionDirectoryResolver {

  private static final @NotNull String REGION_FOLDER = "region";

  private RegionDirectoryResolver() {
    super();
  }

  public static @NotNull Path resolveRegionDirectory(final @NotNull ServerLevel world) {
    return DimensionType.getStorageFolder(
            world.dimension(), world.getServer().getWorldPath(LevelResource.ROOT))
        .resolve(REGION_FOLDER)
        .normalize();
  }

  public static @Nullable Path resolveExistingRegionDirectory(final @NotNull ServerLevel world) {
    final @NotNull Path regionDirectory = resolveRegionDirectory(world);
    return Files.isDirectory(regionDirectory) ? regionDirectory : null;
  }
}
