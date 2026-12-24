package net.aerulion.taerra.rendering.source;

import static org.junit.jupiter.api.Assertions.assertSame;

import net.aerulion.taerra.testing.CoreBootstrap;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BiomeLookupTest {

  @Test
  @DisplayName("a biome is found by its key, and an unknown or malformed one reads as plains")
  void findsBiomes() {
    final BiomeLookup biomes = new BiomeLookup(CoreBootstrap.registries());

    assertSame(CoreBootstrap.biome(Biomes.DESERT), biomes.named("minecraft:desert"));
    assertSame(CoreBootstrap.biome(Biomes.PLAINS), biomes.named("gone:biome"));
    assertSame(CoreBootstrap.biome(Biomes.PLAINS), biomes.named("Not A Key"));
    assertSame(CoreBootstrap.biome(Biomes.PLAINS), biomes.fallback());
  }
}
