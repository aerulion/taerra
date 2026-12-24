package net.aerulion.taerra.rendering.source;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import org.jetbrains.annotations.NotNull;

public record LiveChunk(
    @NotNull List<PalettedContainer<BlockState>> states,
    @NotNull List<PalettedContainerRO<Holder<Biome>>> biomes,
    @NotNull PalettedContainerFactory factory,
    @NotNull Biome fallbackBiome) {

  public static @NotNull LiveChunk capture(final @NotNull LevelChunk chunk) {
    final @NotNull List<PalettedContainer<BlockState>> states = new ArrayList<>();
    final @NotNull List<PalettedContainerRO<Holder<Biome>>> biomes = new ArrayList<>();
    for (final @NotNull LevelChunkSection section : chunk.getSections()) {
      states.add(section.getStates().copy());
      biomes.add(section.getBiomes().copy());
    }
    return new LiveChunk(
        states,
        biomes,
        chunk.getLevel().palettedContainerFactory(),
        new BiomeLookup(chunk.getLevel().registryAccess()).fallback());
  }
}
