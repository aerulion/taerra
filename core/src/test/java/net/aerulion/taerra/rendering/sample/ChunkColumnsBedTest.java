package net.aerulion.taerra.rendering.sample;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.aerulion.taerra.rendering.block.BlockTypes;
import net.aerulion.taerra.rendering.block.Fluids;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChunkColumnsBedTest {

  private static @NotNull ChunkColumns singleColumn(
      final Runnable ignored, final @NotNull ChunkColumnsBuilder builder) {
    for (int i = 1; i < ChunkColumns.COLUMN_COUNT; i++) {
      builder.completeColumn(null, null);
    }
    return builder.build();
  }

  @Test
  @DisplayName("dry ground reports its own top as the surface to follow")
  void dryGroundBedIsItsTop() {
    final @NotNull ChunkColumnsBuilder builder = ChunkColumns.builder(0, 0);
    builder.addRun(70, 40, Blocks.STONE).completeColumn(null, null);
    assertEquals(70, singleColumn(null, builder).bedY(0));
  }

  @Test
  @DisplayName("a lake reports the bed under it, which is what its shading has to follow")
  void fluidReportsTheBedBeneath() {
    final @NotNull ChunkColumnsBuilder builder = ChunkColumns.builder(0, 0);
    builder.addRun(62, 55, Blocks.WATER).addRun(54, 0, Blocks.SAND).completeColumn(null, null);
    final @NotNull ChunkColumns columns = singleColumn(null, builder);

    assertEquals(62, columns.topY(0), "the surface is still the water");
    assertEquals(54, columns.bedY(0), "but its shading follows the sand beneath");
  }

  @Test
  @DisplayName("fluid all the way down falls back to the bottom of the fluid")
  void bottomlessFluidFallsBack() {
    final @NotNull ChunkColumnsBuilder builder = ChunkColumns.builder(0, 0);
    builder.addRun(62, -64, Blocks.WATER).completeColumn(null, null);
    assertEquals(-64, singleColumn(null, builder).bedY(0));
  }

  @Test
  @DisplayName("an empty column has no bed to follow")
  void emptyColumnHasNoBed() {
    final @NotNull ChunkColumnsBuilder builder = ChunkColumns.builder(0, 0);
    builder.completeColumn(null, null);
    assertEquals(ChunkColumns.EMPTY_COLUMN, singleColumn(null, builder).bedY(0));
  }

  @Test
  @DisplayName(
      "a plant growing up through water is recorded as water, so the surface keeps its level")
  void submergedPlantsBecomeWater() {

    assertEquals(
        Blocks.WATER, BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.KELP))));
    assertEquals(
        Blocks.WATER,
        BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.KELP_PLANT))));
    assertEquals(
        Blocks.WATER, BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.SEAGRASS))));
    assertEquals(
        Blocks.WATER,
        BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.TALL_SEAGRASS))));
  }

  @Test
  @DisplayName("things that sit on the bed with water above them are left alone and stay visible")
  void bedDwellersAreLeftAlone() {
    assertEquals(
        Blocks.BRAIN_CORAL_FAN,
        BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.BRAIN_CORAL_FAN))));
    assertEquals(
        Blocks.SEA_PICKLE,
        BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.SEA_PICKLE))));
    assertEquals(
        Blocks.LILY_PAD,
        BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.LILY_PAD))),
        "a lily pad floats on the surface and should still be drawn");
    assertEquals(
        Blocks.STONE, BlockTypes.byId(Fluids.substituteSubmerged(BlockTypes.id(Blocks.STONE))));
  }

  @Test
  @DisplayName("lava counts as fluid too, so its surface follows the rock under it")
  void lavaIsFluid() {
    assertTrue(Fluids.isFluid(BlockTypes.id(Blocks.WATER)));
    assertTrue(Fluids.isFluid(BlockTypes.id(Blocks.LAVA)));
    assertTrue(Fluids.isFluid(BlockTypes.id(Blocks.BUBBLE_COLUMN)));
    assertFalse(Fluids.isFluid(BlockTypes.id(Blocks.STONE)));
    assertFalse(
        Fluids.isFluid(BlockTypes.id(Blocks.ICE)),
        "frozen water is ground, not something to see through");
  }
}
