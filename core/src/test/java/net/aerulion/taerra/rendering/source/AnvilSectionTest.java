package net.aerulion.taerra.rendering.source;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Random;
import net.aerulion.taerra.testing.CoreBootstrap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnvilSectionTest {

  @Test
  @DisplayName("palette widths on disk follow the game's rules for blocks and biomes")
  void bitsOnDiskMatchTheGame() {

    assertEquals(0, AnvilSection.bitsOnDisk(1, 4, 8));
    assertEquals(4, AnvilSection.bitsOnDisk(2, 4, 8));
    assertEquals(4, AnvilSection.bitsOnDisk(16, 4, 8));
    assertEquals(5, AnvilSection.bitsOnDisk(17, 4, 8));
    assertEquals(8, AnvilSection.bitsOnDisk(256, 4, 8));
    assertEquals(9, AnvilSection.bitsOnDisk(257, 4, 8));

    assertEquals(1, AnvilSection.bitsOnDisk(2, 1, 3));
    assertEquals(3, AnvilSection.bitsOnDisk(8, 1, 3));
    assertEquals(4, AnvilSection.bitsOnDisk(9, 1, 3));
  }

  @Test
  @DisplayName("unpacking a whole section agrees with reading each entry on its own")
  void unpackAllMatchesSingleReads() {
    final @NotNull Random random = new Random(7);
    for (int bits = 1; bits <= 12; bits++) {
      final long @NotNull [] data = new long[(4096 + 64 / bits - 1) / (64 / bits)];
      for (int i = 0; i < data.length; i++) {
        data[i] = random.nextLong();
      }
      final int paletteSize = Math.max(1, (1 << bits) - 3);
      final short @NotNull [] all = AnvilSection.unpackAll(data, bits, paletteSize);
      for (int index = 0; index < 4096; index++) {
        final int single = AnvilSection.unpack(data, bits, index);
        assertEquals(
            single < paletteSize ? single : 0, all[index], "bits=" + bits + " index=" + index);
      }
    }
  }

  @Test
  @DisplayName("every block has the biome the game has there, in a loaded chunk and a saved one")
  void readsTheBiomeOfEachBlock() {
    final @NotNull PalettedContainerFactory factory =
        PalettedContainerFactory.create(CoreBootstrap.registries());
    final @NotNull List<Holder.Reference<Biome>> all =
        CoreBootstrap.registries().lookupOrThrow(Registries.BIOME).listElements().toList();
    for (final int count : new int[] {1, 2, 3, 5, 9, 17, 40}) {
      final @NotNull Random random = new Random(count);
      final @NotNull PalettedContainer<Holder<Biome>> biomes = factory.createForBiomes();
      for (int block = 0; block < 4096; block++) {
        biomes.getAndSetUnchecked(
            block & 15, block >> 8, block >> 4 & 15, all.get(random.nextInt(count)));
      }
      final @NotNull CompoundTag saved = new CompoundTag();
      saved.put(
          "biomes",
          factory.biomeContainerCodec().encodeStart(NbtOps.INSTANCE, biomes).getOrThrow());

      for (final @NotNull AnvilSection section :
          List.of(
              AnvilSection.pack(factory.createForBlockStates(), biomes, factory),
              AnvilSection.decode(
                  saved,
                  ChunkFormat.MINECRAFT_26_4,
                  new BiomeLookup(CoreBootstrap.registries()),
                  false))) {
        for (int block = 0; block < 4096; block++) {
          assertSame(
              biomes.get(block & 15, block >> 8, block >> 4 & 15).value(),
              section.biomeAt(block & 15, block >> 8, block >> 4 & 15),
              count + " biomes, block " + block);
        }
      }
    }
  }

  @Test
  @DisplayName("a chunk saved before 26.4 keeps one biome for every four blocks")
  void readsOlderBiomes() {
    final @NotNull PalettedContainerFactory factory =
        PalettedContainerFactory.create(CoreBootstrap.registries());
    final @NotNull PalettedContainer<Holder<Biome>> biomes = factory.createForNoiseBiomes();
    biomes.getAndSetUnchecked(
        1,
        2,
        3,
        CoreBootstrap.registries().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.JUNGLE));
    final @NotNull CompoundTag saved = new CompoundTag();
    saved.put(
        "biomes",
        factory.noiseBiomeContainerCodec().encodeStart(NbtOps.INSTANCE, biomes).getOrThrow());
    final @NotNull AnvilSection section =
        AnvilSection.decode(
            saved, ChunkFormat.MINECRAFT_26_3, new BiomeLookup(CoreBootstrap.registries()), false);

    assertSame(CoreBootstrap.biome(Biomes.JUNGLE), section.biomeAt(4, 8, 12));
    assertSame(CoreBootstrap.biome(Biomes.JUNGLE), section.biomeAt(7, 11, 15));
    assertSame(CoreBootstrap.biome(Biomes.PLAINS), section.biomeAt(8, 8, 12));
  }
}
