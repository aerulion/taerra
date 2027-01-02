package net.aerulion.taerra.mod.map;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record Place(int x, @Nullable Integer y, int z) {

  public static @Nullable Integer coordinate(final @NotNull String text) {
    try {
      return Integer.parseInt(text);
    } catch (final NumberFormatException e) {
      return null;
    }
  }

  public static @Nullable Place parse(
      final @NotNull String x, final @NotNull String y, final @NotNull String z) {
    final @Nullable Integer blockX = coordinate(x);
    final @Nullable Integer blockY = coordinate(y);
    final @Nullable Integer blockZ = coordinate(z);
    return blockX == null || blockZ == null || (blockY == null && !y.isEmpty())
        ? null
        : new Place(blockX, blockY, blockZ);
  }

  public @Nullable Integer standing() {
    return this.y == null ? null : this.y + 1;
  }

  public @NotNull Component describe() {
    return Component.literal(
        this.y == null ? this.x + ", " + this.z : this.x + ", " + this.y + ", " + this.z);
  }

  public @NotNull String coordinates() {
    return this.y == null ? this.x + " " + this.z : this.x + " " + this.y + " " + this.z;
  }
}
