package net.aerulion.taerra.rendering.source;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.aerulion.taerra.testing.CoreBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.biome.Biomes;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChunkFormatTest {

  private static @NotNull CompoundTag entry(final @NotNull String key, final @NotNull String name) {
    final @NotNull CompoundTag entry = new CompoundTag();
    entry.putString(key, name);
    return entry;
  }

  @Test
  @DisplayName("chunks pick the format of their DataVersion, from 1.18 up to the server's own")
  void dataVersionsPickTheirFormat() {
    assertNull(ChunkFormat.of(0, 5023));
    assertNull(ChunkFormat.of(2859, 5023));
    assertEquals(ChunkFormat.MINECRAFT_1_18, ChunkFormat.of(2860, 5023));
    assertEquals(ChunkFormat.MINECRAFT_1_20_3, ChunkFormat.of(3692, 5023));
    assertEquals(ChunkFormat.MINECRAFT_1_21_9, ChunkFormat.of(5005, 5023));
    assertEquals(ChunkFormat.MINECRAFT_26_3, ChunkFormat.of(5006, 5023));
    assertEquals(ChunkFormat.MINECRAFT_26_3, ChunkFormat.of(5115, 5134));
    assertEquals(ChunkFormat.MINECRAFT_26_4, ChunkFormat.of(5116, 5134));
    assertEquals(ChunkFormat.MINECRAFT_26_4, ChunkFormat.of(5200, 5300));
    assertNull(ChunkFormat.of(5024, 5023));
    assertEquals(2860, ChunkFormat.oldestDataVersion());
  }

  @Test
  @DisplayName("palettes before 26.3 name their blocks in Name compounds")
  void nameCompoundPalette() {
    final @NotNull ListTag palette = new ListTag();
    palette.add(entry("Name", "minecraft:deepslate"));
    palette.add(new CompoundTag());

    assertEquals("minecraft:deepslate", ChunkFormat.MINECRAFT_1_21_9.blockStateName(palette, 0));
    assertEquals("", ChunkFormat.MINECRAFT_1_21_9.blockStateName(palette, 1));
  }

  @Test
  @DisplayName("blocks renamed since a chunk was saved read under their current name")
  void renamedBlocks() {
    final @NotNull ListTag palette = new ListTag();
    palette.add(entry("Name", "minecraft:grass"));
    palette.add(entry("Name", "minecraft:chain"));

    assertEquals("minecraft:short_grass", ChunkFormat.MINECRAFT_1_18.blockStateName(palette, 0));
    assertEquals("minecraft:iron_chain", ChunkFormat.MINECRAFT_1_18.blockStateName(palette, 1));
    assertEquals("minecraft:grass", ChunkFormat.MINECRAFT_1_20_3.blockStateName(palette, 0));
    assertEquals("minecraft:iron_chain", ChunkFormat.MINECRAFT_1_20_3.blockStateName(palette, 1));
    assertEquals("minecraft:chain", ChunkFormat.MINECRAFT_1_21_9.blockStateName(palette, 1));
  }

  @Test
  @DisplayName("chunks before 26.4 keep their status in Status, later ones in status")
  void statusKey() {
    final @NotNull CompoundTag before = entry("Status", "minecraft:full");
    final @NotNull CompoundTag after = entry("status", "minecraft:noise_biomes");

    assertEquals("minecraft:full", ChunkFormat.MINECRAFT_26_3.status(before));
    assertEquals("", ChunkFormat.MINECRAFT_26_3.status(after));
    assertEquals("minecraft:noise_biomes", ChunkFormat.MINECRAFT_26_4.status(after));
    assertEquals("", ChunkFormat.MINECRAFT_26_4.status(before));
  }

  private static @NotNull CompoundTag upgraded(final @NotNull CompoundTag chunk) {
    return DataFixTypes.CHUNK.update(DataFixers.getDataFixer(), chunk, 5023, 5141);
  }

  @Test
  @DisplayName("a finished chunk the game upgraded to 26.4 but not loaded fully stays on the map")
  void upgradedChunkAwaitingBiomes() {
    final @NotNull CompoundTag biomes = new CompoundTag();
    final @NotNull ListTag names = new ListTag();
    names.add(StringTag.valueOf("minecraft:jungle"));
    biomes.put("palette", names);
    final @NotNull CompoundTag section = new CompoundTag();
    section.putByte("Y", (byte) 0);
    section.put("biomes", biomes);
    final @NotNull ListTag sections = new ListTag();
    sections.add(section);
    final @NotNull CompoundTag saved = entry("Status", "minecraft:full");
    saved.put("sections", sections);

    final @NotNull CompoundTag chunk = upgraded(saved);
    assertEquals("minecraft:noise_biomes", chunk.getStringOr("status", ""));
    assertEquals("minecraft:full", ChunkFormat.MINECRAFT_26_4.status(chunk));

    final @NotNull CompoundTag placeholder = new CompoundTag();
    final @NotNull ListTag plains = new ListTag();
    plains.add(StringTag.valueOf("minecraft:plains"));
    placeholder.put("palette", plains);
    chunk.getListOrEmpty("sections").getCompoundOrEmpty(0).put("biomes", placeholder);
    assertSame(
        CoreBootstrap.biome(Biomes.JUNGLE),
        ParsedAnvilChunk.fromNbt(
                chunk,
                ChunkFormat.MINECRAFT_26_4,
                new BiomeLookup(CoreBootstrap.registries()),
                0,
                16)
            .biomeAt(0, 0, 0));
  }

  @Test
  @DisplayName("an upgraded chunk that still lacks terrain or features stays off the map")
  void upgradedChunkUnfinished() {
    assertEquals(
        "minecraft:terrain",
        ChunkFormat.MINECRAFT_26_4.status(upgraded(entry("Status", "minecraft:terrain"))));

    final @NotNull CompoundTag belowZero = entry("Status", "minecraft:terrain");
    belowZero.put("below_zero_retrogen", entry("target_status", "minecraft:full"));
    assertEquals("minecraft:noise_biomes", ChunkFormat.MINECRAFT_26_4.status(upgraded(belowZero)));
  }

  @Test
  @DisplayName("26.3 palettes name their blocks as strings, or in id compounds with properties")
  void minecraft26_3Palette() {
    final @NotNull ListTag palette = new ListTag();
    palette.add(StringTag.valueOf("minecraft:stone"));
    final @NotNull CompoundTag withProperties = entry("id", "minecraft:tall_seagrass");
    withProperties.put("properties", new CompoundTag());
    palette.add(withProperties);
    palette.add(new CompoundTag());

    assertEquals("minecraft:stone", ChunkFormat.MINECRAFT_26_3.blockStateName(palette, 0));
    assertEquals("minecraft:tall_seagrass", ChunkFormat.MINECRAFT_26_3.blockStateName(palette, 1));
    assertEquals("", ChunkFormat.MINECRAFT_26_3.blockStateName(palette, 2));
  }
}
