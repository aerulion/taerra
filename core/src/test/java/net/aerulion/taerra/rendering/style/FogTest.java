package net.aerulion.taerra.rendering.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.aerulion.taerra.rendering.block.BlockTypes;
import net.aerulion.taerra.rendering.sample.ChunkColumns;
import net.aerulion.taerra.rendering.sample.ChunkColumnsBuilder;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FogTest {

  private static final int GROUND = 0xFF336633;
  private static final int[] FLAT = {63, 63, 63, 63, 63, 63, 63, 63, 63};
  private static final byte[] ALONE = new byte[Fog.AROUND * Fog.AROUND];

  static {
    ALONE[Fog.around(0, 0)] = Fog.HIDDEN;
  }

  private static ChunkColumns flat(final int chunkX, final int chunkZ) {
    final ChunkColumnsBuilder builder = ChunkColumns.builder(chunkX, chunkZ);
    for (int column = 0; column < ChunkColumns.COLUMN_COUNT; column++) {
      builder
          .addRun(63, 0, BlockTypes.id(Blocks.GRASS_BLOCK))
          .completeColumn(null, BlockTypes.NONE);
    }
    return builder.build();
  }

  private static int density(final int mist) {
    return mist & 15;
  }

  private static int[] mistBeside(final int offsetX) {
    final byte[] hiddenAround = new byte[Fog.AROUND * Fog.AROUND];
    hiddenAround[Fog.around(offsetX, 0)] = Fog.HIDDEN;
    return Fog.mist(4, 7, flat(4, 7), FLAT, hiddenAround);
  }

  @Test
  @DisplayName("mist always covers the border of a hidden chunk")
  void mistCoversBorder() {
    final int[] mist = mistBeside(-1);
    for (int localZ = 0; localZ < 16; localZ++) {
      for (int localX = 0; localX < 4; localX++) {
        assertEquals(15, density(mist[(localX << 4) | localZ]));
      }
    }
  }

  @Test
  @DisplayName("mist is gone by the edge of its reach")
  void mistEndsWithinReach() {
    for (final int column : mistBeside(-Fog.REACH_CHUNKS)) {
      assertEquals(0, density(column));
    }
  }

  @Test
  @DisplayName("the veil hides low ground and leaves what rises through it clear")
  void veilCoversBelowLayer() {
    final int fog = Fog.hidden(0, 0, FLAT, ALONE, false)[0];
    final int low = Fog.veil(GROUND, fog, 3.5f, 9.5f, 63);

    assertNotEquals(GROUND, low);
    assertEquals(GROUND, Fog.veil(GROUND, fog, 3.5f, 9.5f, Fog.layerY(fog)));
    assertEquals(GROUND, Fog.veil(GROUND, Fog.NO_MIST, 3.5f, 9.5f, 63));
  }

  @Test
  @DisplayName("the veil billows instead of lying flat")
  void veilBillows() {
    final int fog = Fog.hidden(0, 0, FLAT, ALONE, false)[0];
    final Set<Integer> colors = new HashSet<>();
    for (int x = 0; x < 96; x++) {
      for (int z = 0; z < 96; z++) {
        colors.add(Fog.veil(GROUND, fog, x + 0.5f, z + 0.5f, 63));
      }
    }
    assertTrue(colors.size() >= 3);
  }

  @Test
  @DisplayName("opaque fog looks the same whatever lies beneath it")
  void fogHidesEverything() {
    final int fog = Fog.hidden(0, 0, FLAT, ALONE, false)[0];
    for (int x = 0; x < 64; x++) {
      for (int z = 0; z < 64; z++) {
        assertEquals(
            Fog.veil(GROUND, fog, x + 0.5f, z + 0.5f, 63),
            Fog.veil(0xFFC03020, fog, x + 0.5f, z + 0.5f, 63));
      }
    }
  }

  @Test
  @DisplayName("a veil lets the ground beneath show through")
  void veilShowsThrough() {
    final int veil = Fog.hidden(0, 0, FLAT, ALONE, true)[0];
    assertTrue(Fog.veiled(veil));
    assertNotEquals(
        Fog.veil(GROUND, veil, 3.5f, 9.5f, 63), Fog.veil(0xFFC03020, veil, 3.5f, 9.5f, 63));
  }

  @Test
  @DisplayName("a veil is mostly dense, with only some thin patches")
  void veilLeansDense() {
    final int veil = Fog.hidden(0, 0, FLAT, ALONE, true)[0];
    final Fog.Cell cell = new Fog.Cell();
    int thin = 0;
    int total = 0;
    for (int x = 0; x < 2048; x += 4) {
      for (int z = 0; z < 2048; z += 4) {
        if ((Fog.overlay(veil, x + 0.5f, z + 0.5f, 63, cell) >>> 24) <= 0xC0) {
          thin++;
        }
        total++;
      }
    }
    final float share = (float) thin / total;
    assertTrue(share > 0.1f && share < 0.3f, "thin share " + share);
  }

  @Test
  @DisplayName("spill drawn as an overlay over the ground looks like spill baked into it")
  void overlayMatchesVeil() {
    final int[] mist = mistBeside(-1);
    final Fog.Cell cell = new Fog.Cell();
    for (int column = 0; column < ChunkColumns.COLUMN_COUNT; column++) {
      final float x = 64 + (column >> 4) + 0.5f;
      final float z = 112 + (column & 15) + 0.5f;
      final int baked = Fog.veil(GROUND, mist[column], x, z, 63);
      final int stacked = Fog.over(Fog.overlay(mist[column], x, z, 63, cell), GROUND);
      for (int shift = 0; shift <= 16; shift += 8) {
        assertTrue(
            Math.abs(((baked >> shift) & 0xFF) - ((stacked >> shift) & 0xFF)) <= 2,
            "column " + column);
      }
    }
    assertEquals(0, Fog.overlay(Fog.NO_MIST, 0.5f, 0.5f, 63, cell));
  }

  @Test
  @DisplayName("clouds split cleanly from the fog beneath them")
  void skySplitsFromFog() {
    final byte[] wide = new byte[Fog.AROUND * Fog.AROUND];
    for (int x = -Fog.REACH_CHUNKS; x <= Fog.REACH_CHUNKS; x++) {
      for (int z = -Fog.REACH_CHUNKS; z <= Fog.REACH_CHUNKS; z++) {
        wide[Fog.around(x, z)] = Fog.HIDDEN;
      }
    }
    int clouds = 0;
    for (final int mist : Fog.hidden(0, 0, FLAT, wide, false)) {
      assertTrue(!Fog.sky(Fog.withoutSky(mist)));
      assertEquals(mist & 15, Fog.withoutSky(mist) & 15);
      if (Fog.sky(mist)) {
        clouds++;
        assertTrue(Fog.sky(Fog.skyOnly(mist)));
        assertEquals(0, Fog.skyOnly(mist) & 15);
      }
    }
    assertTrue(clouds > 0);
  }
}
