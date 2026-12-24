package net.aerulion.taerra.rendering.color;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.logging.Logger;
import net.aerulion.taerra.rendering.block.BlockShape;
import net.aerulion.taerra.rendering.block.BlockTypes;
import net.aerulion.taerra.util.HexColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BlockDataStoreImpl implements BlockDataStore {

  private static final @NotNull String RESOURCE_PATH = "/block_data.json";

  private static final @NotNull ObjectMapper OBJECT_MAPPER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  private static final int OPAQUE = 0xFF000000;
  private static final int FALLBACK_RGB = 0xFFFF00FF;
  private static final @NotNull BlockRenderData FALLBACK =
      new BlockRenderData(FALLBACK_RGB, FALLBACK_RGB, BlockShape.FULL, false, false);

  private final @NotNull Logger logger;

  private final BlockRenderData @NotNull [] entries = new BlockRenderData[BlockTypes.count()];

  private final BlockShape @NotNull [] shapes = new BlockShape[BlockTypes.count()];
  private int loadedEntries;

  public BlockDataStoreImpl(final @NotNull Logger logger) {
    super();
    this.logger = logger;
    load();
    resolveShapes();
  }

  private static int parseRgb(final @Nullable String value) {
    final @NotNull OptionalInt rgb = HexColors.parseRgb(value);
    return rgb.isPresent() ? OPAQUE | rgb.getAsInt() : FALLBACK_RGB;
  }

  private static @NotNull BlockShape parseShape(final @Nullable String value) {
    if (value == null) {
      return BlockShape.FULL;
    }
    return switch (value.trim().toLowerCase(Locale.ROOT)) {
      case "none" -> BlockShape.NONE;
      case "thin" -> BlockShape.THIN;
      default -> BlockShape.FULL;
    };
  }

  static @Nullable BlockRenderData invisibleFallback(
      final @Nullable BlockRenderData generated, final boolean renderedAsNothing) {
    if (generated != null || !renderedAsNothing) {
      return null;
    }
    return new BlockRenderData(FALLBACK_RGB, FALLBACK_RGB, BlockShape.NONE, false, false);
  }

  static @NotNull BlockRenderData moddedFallback(final int mapColor) {
    return new BlockRenderData(
        OPAQUE | mapColor,
        OPAQUE | mapColor,
        mapColor == 0 ? BlockShape.NONE : BlockShape.FULL,
        false,
        false);
  }

  private void load() {
    try (final @Nullable InputStream inputStream =
            BlockDataStoreImpl.class.getResourceAsStream(RESOURCE_PATH)) {
      if (inputStream == null) {
        this.logger.severe("Missing block data resource " + RESOURCE_PATH);
        return;
      }
      final @NotNull Map<String, BlockDataEntry> raw =
          OBJECT_MAPPER.readValue(
              inputStream,
              OBJECT_MAPPER
                  .getTypeFactory()
                  .constructMapType(Map.class, String.class, BlockDataEntry.class));
      int unknownBlocks = 0;
      for (final Map.@NotNull Entry<String, BlockDataEntry> entry : raw.entrySet()) {
        final @Nullable Block blockType = BlockTypes.byKey(entry.getKey().toLowerCase(Locale.ROOT));
        if (blockType == null) {
          unknownBlocks++;
          continue;
        }
        final @NotNull BlockDataEntry value = entry.getValue();
        this.entries[BlockTypes.id(blockType)] =
            new BlockRenderData(
                parseRgb(value.top()),
                parseRgb(value.side()),
                parseShape(value.shape()),
                Boolean.TRUE.equals(value.tintTop()),
                Boolean.TRUE.equals(value.tintSide()));
        this.loadedEntries++;
      }
      final int invisibleBlocks = markInvisibleBlocks();
      this.logger.fine(
          "Loaded "
              + this.loadedEntries
              + " block definitions ("
              + invisibleBlocks
              + " invisible, "
              + unknownBlocks
              + " unknown to this version)");
    } catch (final IOException e) {
      this.logger.severe(
          "Failed to read block data resource " + RESOURCE_PATH + ": " + e.getMessage());
    }
  }

  private void resolveShapes() {
    for (int id = 0; id < this.shapes.length; id++) {
      final @NotNull Block blockType = BlockTypes.byId(id);
      this.shapes[id] = BlockTypes.isAir(blockType) ? BlockShape.NONE : dataFor(blockType).shape();
    }
  }

  private int markInvisibleBlocks() {
    int marked = 0;
    for (final @NotNull Block blockType : BuiltInRegistries.BLOCK) {
      final @Nullable BlockRenderData filled =
          invisibleFallback(
              this.entries[BlockTypes.id(blockType)],
              blockType.defaultBlockState().getRenderShape() == RenderShape.INVISIBLE);
      if (filled != null) {
        this.entries[BlockTypes.id(blockType)] = filled;
        marked++;
      } else if (this.entries[BlockTypes.id(blockType)] == null
          && !BuiltInRegistries.BLOCK
              .getKey(blockType)
              .getNamespace()
              .equals(Identifier.DEFAULT_NAMESPACE)) {
        this.entries[BlockTypes.id(blockType)] = moddedFallback(blockType.defaultMapColor().col);
      }
    }
    return marked;
  }

  @Override
  public @NotNull BlockRenderData dataFor(final @NotNull Block blockType) {
    final @Nullable BlockRenderData data = this.entries[BlockTypes.id(blockType)];
    return data == null ? FALLBACK : data;
  }

  @Override
  public @NotNull BlockShape shapeOf(final @NotNull Block blockType) {
    return this.shapes[BlockTypes.id(blockType)];
  }

  @Override
  public @NotNull BlockShape shapeOf(final int blockId) {
    return this.shapes[blockId];
  }
}
