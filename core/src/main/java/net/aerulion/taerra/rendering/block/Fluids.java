package net.aerulion.taerra.rendering.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

public final class Fluids {

  private static final int WATER = BlockTypes.id(Blocks.WATER);
  private static final boolean @NotNull [] SUBMERGED = new boolean[BlockTypes.count()];
  private static final boolean @NotNull [] FLUID = new boolean[BlockTypes.count()];
  private static final boolean @NotNull [] CLEAR_WATER = new boolean[BlockTypes.count()];

  static {
    for (final @NotNull Block blockType :
        List.of(Blocks.KELP, Blocks.KELP_PLANT, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS)) {
      SUBMERGED[BlockTypes.id(blockType)] = true;
    }
    for (final @NotNull Block blockType :
        List.of(Blocks.WATER, Blocks.LAVA, Blocks.BUBBLE_COLUMN)) {
      FLUID[BlockTypes.id(blockType)] = true;
    }
    CLEAR_WATER[WATER] = true;
    CLEAR_WATER[BlockTypes.id(Blocks.BUBBLE_COLUMN)] = true;
  }

  private Fluids() {
    super();
  }

  public static int substituteSubmerged(final int blockId) {
    return SUBMERGED[blockId] ? WATER : blockId;
  }

  public static void reportUnhandled(final @NotNull Platform platform) {
    final @NotNull List<String> candidates = new ArrayList<>();
    for (int id = 0; id < BlockTypes.count(); id++) {
      final @NotNull Block blockType = BlockTypes.byId(id);
      if (FLUID[id] || SUBMERGED[id]) {
        continue;
      }
      if (!blockType.defaultBlockState().getFluidState().isEmpty()) {
        candidates.add(BlockTypes.name(blockType));
      }
    }
    if (candidates.isEmpty()) {
      return;
    }
    candidates.sort(Comparator.naturalOrder());
    platform
        .logger()
        .fine(
            "Waterlogged blocks not rendered as water: "
                + String.join(", ", candidates)
                + " (add any that can reach the surface to Fluids)");
  }

  public static boolean isClearWater(final int blockId) {
    return CLEAR_WATER[blockId];
  }

  public static boolean isFluid(final int blockId) {
    return FLUID[blockId];
  }
}
