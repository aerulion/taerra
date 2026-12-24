package net.aerulion.taerra.region;

import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.region.Region;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public record RegionImpl(@NotNull MapRegion region) implements Region {

  @Override
  public @NotNull UUID id() {
    return this.region.id();
  }

  @Override
  public @NotNull String name() {
    return this.region.name();
  }

  @Override
  public @NotNull String world() {
    return this.region.world();
  }

  @Override
  public int color() {
    return this.region.color();
  }

  @Override
  public net.aerulion.taerra.api.region.@NotNull RegionFog fog() {
    return net.aerulion.taerra.api.region.RegionFog.valueOf(this.region.fog().name());
  }

  @Override
  public boolean discoverable() {
    return this.region.discoverable();
  }

  @Override
  public boolean contains(final int chunkX, final int chunkZ) {
    return this.region.contains(chunkX, chunkZ);
  }

  @Override
  public boolean contains(final @NotNull String world, final @NotNull Position position) {
    return world.equals(this.region.world())
        && contains(Mth.floor(position.x()) >> 4, Mth.floor(position.z()) >> 4);
  }
}
