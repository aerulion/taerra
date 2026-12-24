package net.aerulion.taerra.rendering.color;

import net.aerulion.taerra.rendering.block.BlockTypes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface MapColorResolver {

  @NotNull
  BlockColors colorsOf(@NotNull Block blockType);

  default @NotNull BlockColors colorsOf(final int blockId) {
    return colorsOf(BlockTypes.byId(blockId));
  }

  default boolean tintVaries(final @NotNull Biome biome) {
    return false;
  }

  default @Nullable TintColors tintAt(
      final @Nullable Biome biome, final int blockX, final int blockZ) {
    return null;
  }
}
