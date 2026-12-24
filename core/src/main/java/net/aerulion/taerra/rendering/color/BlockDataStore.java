package net.aerulion.taerra.rendering.color;

import net.aerulion.taerra.rendering.block.BlockShapeResolver;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

public sealed interface BlockDataStore extends BlockShapeResolver permits BlockDataStoreImpl {

  @NotNull
  BlockRenderData dataFor(@NotNull Block blockType);
}
