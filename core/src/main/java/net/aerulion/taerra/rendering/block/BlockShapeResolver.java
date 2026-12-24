package net.aerulion.taerra.rendering.block;

import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

@FunctionalInterface
public interface BlockShapeResolver {

  @NotNull
  BlockShape shapeOf(@NotNull Block blockType);

  default @NotNull BlockShape shapeOf(final int blockId) {
    return shapeOf(BlockTypes.byId(blockId));
  }
}
