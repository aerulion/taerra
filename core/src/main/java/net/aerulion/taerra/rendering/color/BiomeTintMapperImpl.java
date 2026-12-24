package net.aerulion.taerra.rendering.color;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BiomeTintMapperImpl implements BiomeTintMapper {

  private static final int OPAQUE = 0xFF000000;
  private static final int RGB_MASK = 0x00FFFFFF;

  private static final int LILY_PAD_TINT = 0x208030;

  private final @NotNull Map<Block, BiomeTint> tints = buildTints();

  private final @NotNull Map<Biome, BiomeColors> biomeColors = new ConcurrentHashMap<>();

  public BiomeTintMapperImpl() {
    super();
  }

  private static @NotNull Map<Block, BiomeTint> buildTints() {
    final @NotNull Map<Block, BiomeTint> tints = new Reference2ObjectOpenHashMap<>();
    for (final @NotNull Block blockType :
        List.of(Blocks.WATER, Blocks.BUBBLE_COLUMN, Blocks.WATER_CAULDRON)) {
      tints.put(blockType, BiomeTint.WATER);
    }
    for (final @NotNull Block blockType :
        List.of(
            Blocks.GRASS_BLOCK,
            Blocks.SHORT_GRASS,
            Blocks.TALL_GRASS,
            Blocks.FERN,
            Blocks.LARGE_FERN,
            Blocks.BUSH,
            Blocks.SUGAR_CANE)) {
      tints.put(blockType, BiomeTint.GRASS);
    }
    for (final @NotNull Block blockType :
        List.of(
            Blocks.OAK_LEAVES,
            Blocks.JUNGLE_LEAVES,
            Blocks.ACACIA_LEAVES,
            Blocks.DARK_OAK_LEAVES,
            Blocks.MANGROVE_LEAVES,
            Blocks.VINE)) {
      tints.put(blockType, BiomeTint.FOLIAGE);
    }
    tints.put(Blocks.LEAF_LITTER, BiomeTint.DRY_FOLIAGE);
    tints.put(Blocks.BIRCH_LEAVES, BiomeTint.BIRCH_FOLIAGE);
    tints.put(Blocks.SPRUCE_LEAVES, BiomeTint.EVERGREEN_FOLIAGE);
    tints.put(Blocks.LILY_PAD, BiomeTint.LILY_PAD);
    return tints;
  }

  private static int tintBaseColor(final int baseRgb, final int tintRgb) {
    final int red = (((baseRgb >> 16) & 0xFF) * ((tintRgb >> 16) & 0xFF)) / 255;
    final int green = (((baseRgb >> 8) & 0xFF) * ((tintRgb >> 8) & 0xFF)) / 255;
    final int blue = ((baseRgb & 0xFF) * (tintRgb & 0xFF)) / 255;
    return OPAQUE | (red << 16) | (green << 8) | blue;
  }

  @Override
  public @Nullable BiomeTint tintOf(final @NotNull Block blockType) {
    return this.tints.get(blockType);
  }

  @Override
  public boolean tintVaries(final @NotNull Biome biome) {
    return this.biomeColors.computeIfAbsent(biome, BiomeColors::of).swampGrass();
  }

  @Override
  public @NotNull TintColors tintAt(final @NotNull Biome biome, final int x, final int z) {
    final @NotNull BiomeColors colors = this.biomeColors.computeIfAbsent(biome, BiomeColors::of);
    if (!colors.swampGrass()) {
      return colors.tint();
    }
    final @NotNull TintColors tint = colors.tint();
    return new TintColors(
        tint.water(), biome.getGrassColor(x, z), tint.foliage(), tint.dryFoliage());
  }

  @Override
  public int applyBiomeTint(
      final int baseRgb, final @Nullable BiomeTint tint, final @Nullable TintColors colors) {
    if (tint == null || colors == null) {
      return baseRgb;
    }
    return switch (tint) {
      case WATER -> OPAQUE | (colors.water() & RGB_MASK);
      case GRASS -> tintBaseColor(baseRgb, colors.grass());
      case FOLIAGE -> tintBaseColor(baseRgb, colors.foliage());
      case DRY_FOLIAGE -> tintBaseColor(baseRgb, colors.dryFoliage());
      case BIRCH_FOLIAGE -> tintBaseColor(baseRgb, FoliageColor.FOLIAGE_BIRCH);
      case EVERGREEN_FOLIAGE -> tintBaseColor(baseRgb, FoliageColor.FOLIAGE_EVERGREEN);
      case LILY_PAD -> tintBaseColor(baseRgb, LILY_PAD_TINT);
    };
  }

  @Override
  public @NotNull Set<Block> tintedBlocks() {
    return Set.copyOf(this.tints.keySet());
  }
}
