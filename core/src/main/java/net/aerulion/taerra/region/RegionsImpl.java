package net.aerulion.taerra.region;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import java.util.function.BiPredicate;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.region.Region;
import net.aerulion.taerra.api.region.Regions;
import net.aerulion.taerra.util.Keys;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record RegionsImpl(
    @NotNull MapRegions regions,
    @NotNull RegionDiscoveries discoveries,
    @NotNull BiPredicate<UUID, MapRegion> discover)
    implements Regions {

  @Override
  public @NotNull Collection<Region> all() {
    return this.regions.all().stream().<Region>map(RegionImpl::new).toList();
  }

  @Override
  public @NotNull Collection<Region> in(final @NotNull String world) {
    return this.regions.in(Keys.require(world)).stream().<Region>map(RegionImpl::new).toList();
  }

  @Override
  public @Nullable Region get(final @NotNull UUID id) {
    final @Nullable MapRegion region = this.regions.get(id);
    return region == null ? null : new RegionImpl(region);
  }

  @Override
  public @Nullable Region at(final @NotNull String world, final @NotNull Position position) {
    final @Nullable MapRegion region =
        this.regions.at(
            Keys.require(world), Mth.floor(position.x()) >> 4, Mth.floor(position.z()) >> 4);
    return region == null ? null : new RegionImpl(region);
  }

  @Override
  public boolean discovered(final @NotNull UUID player, final @NotNull Region region) {
    return discoveredAt(player, region) != null;
  }

  @Override
  public @Nullable Instant discoveredAt(final @NotNull UUID player, final @NotNull Region region) {
    final @Nullable MapRegion current = this.regions.get(region.id());
    final long at = current == null ? 0L : this.discoveries.discoveredAt(player, current);
    return at > 0L ? Instant.ofEpochMilli(at) : null;
  }

  @Override
  public boolean discover(final @NotNull UUID player, final @NotNull Region region) {
    final @Nullable MapRegion current = this.regions.get(region.id());
    return current != null && current.discoverable() && this.discover.test(player, current);
  }
}
