package net.aerulion.taerra.world;

import net.aerulion.taerra.model.WorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import org.jetbrains.annotations.NotNull;

public record Bounds(@NotNull String world, int minY, int maxY, @NotNull WorldBorder border) {

  public static @NotNull Bounds of(final @NotNull ServerLevel level) {
    return new Bounds(
        WorldKeys.id(level), level.getMinY(), level.getMaxY() + 1, level.getWorldBorder());
  }

  public boolean inside(final int x, final int z) {
    return this.border.isWithinBounds(new BlockPos(x, 0, z));
  }

  public boolean near(final double x, final double z) {
    final double reach = this.border.getSize() / 2 + 1;
    return Math.abs(x - this.border.getCenterX()) <= reach
        && Math.abs(z - this.border.getCenterZ()) <= reach;
  }
}
