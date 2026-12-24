package net.aerulion.taerra.rendering.sample;

import static org.junit.jupiter.api.Assertions.assertEquals;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.aerulion.taerra.limit.WorldLimits;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.region.MapRegion;
import net.aerulion.taerra.region.MapRegions;
import net.aerulion.taerra.region.RegionFog;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChunkColumnsCacheImplTest {

  private static final String WORLD = "minecraft:overworld";

  @TempDir Path folder;

  private @NotNull Platform platform() {
    return new TestPlatform(this.folder.toFile());
  }

  private static @NotNull ChunkColumnsCacheImpl cache(
      final @NotNull Platform platform, final @NotNull MapRegions regions) {
    return new ChunkColumnsCacheImpl(
        platform,
        256,
        _ -> {
          throw new UnsupportedOperationException();
        },
        new WorldLimits(platform),
        regions);
  }

  @Test
  @DisplayName("a spill layer never carries another region's own fog")
  void spillLeavesOtherRegionsBare() {
    final @NotNull Platform platform = platform();
    final @NotNull MapRegions regions = new MapRegions(platform);
    final @NotNull UUID own = UUID.randomUUID();
    regions.put(region(own, 0, 0));
    regions.put(region(UUID.randomUUID(), 100, 0));
    regions.put(region(UUID.randomUUID(), 3, 0));
    final @NotNull ChunkColumnsCacheImpl cache = cache(platform, regions);
    final @NotNull FogView spill = FogView.spill(own);

    assertEquals(ChunkColumnsCacheImpl.SKY, cache.variant(WORLD, 0, 0, spill));
    assertEquals(ChunkColumnsCacheImpl.BARE, cache.variant(WORLD, 100, 0, spill));
    assertEquals(ChunkColumnsCacheImpl.PLAIN, cache.variant(WORLD, 50, 0, spill));
    assertEquals(regions.index(own), cache.variant(WORLD, 2, 0, spill));
    assertEquals(regions.index(own), cache.variant(WORLD, 3, 0, spill));
    assertEquals(ChunkColumnsCacheImpl.FOGGED, cache.variant(WORLD, 100, 0, FogView.BASE));
  }

  @Test
  @DisplayName("new ground redraws the fog within two chunks of it, and nothing without fog")
  void groundReachesFogNearby() {
    final @NotNull Platform platform = platform();
    final @NotNull MapRegions regions = new MapRegions(platform);
    final @NotNull ChunkColumnsCacheImpl cache = cache(platform, regions);
    final @NotNull Set<Long> edge = Set.of(ChunkCoordinate.key(10, 0));

    assertEquals(Set.of(), cache.groundDependents(WORLD, edge));

    regions.put(region(UUID.randomUUID(), 0, 0));
    final @NotNull Set<Long> fogged = new HashSet<>();
    for (int chunkZ = -2; chunkZ <= 2; chunkZ++) {
      fogged.add(ChunkCoordinate.key(8, chunkZ));
    }

    assertEquals(fogged, cache.groundDependents(WORLD, edge));
    assertEquals(Set.of(), cache.groundDependents(WORLD, Set.of(ChunkCoordinate.key(11, 0))));
  }

  private static @NotNull MapRegion region(
      final @NotNull UUID id, final int chunkX, final int chunkZ) {
    return MapRegion.of(
        id,
        WORLD,
        "",
        0,
        RegionFog.VEIL,
        true,
        0L,
        new LongOpenHashSet(Set.of(ChunkCoordinate.key(chunkX, chunkZ))));
  }
}
