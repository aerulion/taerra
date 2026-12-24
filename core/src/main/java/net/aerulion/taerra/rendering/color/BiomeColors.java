package net.aerulion.taerra.rendering.color;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import org.jetbrains.annotations.NotNull;

record BiomeColors(@NotNull TintColors tint, boolean swampGrass) {

  static @NotNull BiomeColors of(final @NotNull Biome biome) {
    final @NotNull Biome handle = biome;
    return new BiomeColors(
        new TintColors(
            handle.getWaterColor(),
            handle.getGrassColor(0, 0),
            handle.getFoliageColor(),
            handle.getDryFoliageColor()),
        handle.getSpecialEffects().grassColorModifier()
            == BiomeSpecialEffects.GrassColorModifier.SWAMP);
  }
}
