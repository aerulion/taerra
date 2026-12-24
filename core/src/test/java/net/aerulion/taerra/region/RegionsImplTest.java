package net.aerulion.taerra.region;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.region.Region;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.player.PlayerFiles;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RegionsImplTest {

  private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

  @TempDir Path folder;

  @Test
  @DisplayName("a discovery counts until the region is reset, asked with any snapshot of it")
  void discoveries() {
    final @NotNull TestPlatform platform = new TestPlatform(this.folder.toFile());
    final @NotNull MapRegions regions = new MapRegions(platform);
    final @NotNull RegionDiscoveries discoveries =
        new RegionDiscoveries(new PlayerFiles(platform), regions);
    final @NotNull RegionsImpl api = new RegionsImpl(regions, discoveries, discoveries::discover);
    final @NotNull MapRegion town =
        MapRegionsTest.region(UUID.randomUUID(), "Town", RegionFog.HIDE, ChunkCoordinate.key(0, 0));
    regions.put(town);

    final @Nullable Region found = api.get(town.id());
    assertNotNull(found);
    assertEquals(1, api.all().size());
    assertFalse(api.discovered(ALEX, found));
    assertEquals(found, api.at("minecraft:overworld", new Position(15.9, 64, 0)));
    assertNull(api.at("minecraft:overworld", new Position(-.1, 64, 0)));

    discoveries.discover(ALEX, town);
    final @Nullable Instant at = api.discoveredAt(ALEX, found);
    assertNotNull(at);
    assertTrue(api.discovered(ALEX, found));

    regions.put(town.withReset(at.toEpochMilli()));
    assertFalse(api.discovered(ALEX, found));

    regions.remove(town.id());
    assertNull(api.get(town.id()));
    assertNull(api.discoveredAt(ALEX, found));
    assertTrue(api.all().isEmpty());
  }

  @Test
  @DisplayName("a plugin discovers a discoverable region once, and never one that is not")
  void pluginDiscovers() {
    final @NotNull TestPlatform platform = new TestPlatform(this.folder.toFile());
    final @NotNull MapRegions regions = new MapRegions(platform);
    final @NotNull RegionDiscoveries discoveries =
        new RegionDiscoveries(new PlayerFiles(platform), regions);
    final @NotNull RegionsImpl api = new RegionsImpl(regions, discoveries, discoveries::discover);
    final @NotNull MapRegion town =
        MapRegionsTest.region(UUID.randomUUID(), "Town", RegionFog.HIDE, ChunkCoordinate.key(0, 0));
    final @NotNull MapRegion closed =
        town.with("Closed", 0, RegionFog.HIDE, false, new LongOpenHashSet(new long[] {1L}));
    regions.put(town);

    final @NotNull Region found = new RegionImpl(town);
    assertTrue(api.discover(ALEX, found));
    assertFalse(api.discover(ALEX, found));
    assertTrue(api.discovered(ALEX, found));

    regions.put(closed);
    assertFalse(api.discover(UUID.randomUUID(), found));
  }
}
