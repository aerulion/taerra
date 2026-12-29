package net.aerulion.taerra.rendering.source;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

enum ChunkFormat {
  MINECRAFT_1_18(2860, Palette.NAME_COMPOUNDS, "Status", false, Map.of()),
  MINECRAFT_1_20_3(
      3692,
      Palette.NAME_COMPOUNDS,
      "Status",
      false,
      Map.of("minecraft:grass", "minecraft:short_grass")),
  MINECRAFT_1_21_9(
      4541,
      Palette.NAME_COMPOUNDS,
      "Status",
      false,
      Map.of("minecraft:chain", "minecraft:iron_chain")),
  MINECRAFT_26_3(5006, Palette.IDS, "Status", false, Map.of()),
  MINECRAFT_26_4(5116, Palette.IDS, "status", true, Map.of());

  static {
    final ChunkFormat @NotNull [] formats = values();
    for (int i = formats.length - 2; i >= 0; i--) {
      final @NotNull ChunkFormat next = formats[i + 1];
      final @NotNull Map<String, String> renames = new HashMap<>(next.renamesToCurrent);
      next.blockRenames.forEach((name, renamed) ->
          renames.put(name, next.renamesToCurrent.getOrDefault(renamed, renamed)));
      formats[i].renamesToCurrent = Map.copyOf(renames);
    }
  }

  private final int firstDataVersion;
  private final @NotNull Palette palette;
  private final @NotNull String statusKey;
  private final boolean biomePerBlock;
  private final @NotNull Map<String, String> blockRenames;
  private @NotNull Map<String, String> renamesToCurrent = Map.of();

  ChunkFormat(
      final int firstDataVersion,
      final @NotNull Palette palette,
      final @NotNull String statusKey,
      final boolean biomePerBlock,
      final @NotNull Map<String, String> blockRenames) {
    this.firstDataVersion = firstDataVersion;
    this.palette = palette;
    this.statusKey = statusKey;
    this.biomePerBlock = biomePerBlock;
    this.blockRenames = blockRenames;
  }

  static int oldestDataVersion() {
    return values()[0].firstDataVersion;
  }

  static @Nullable ChunkFormat of(final int dataVersion, final int currentDataVersion) {
    if (dataVersion > currentDataVersion) {
      return null;
    }
    @Nullable ChunkFormat match = null;
    for (final @NotNull ChunkFormat format : values()) {
      if (dataVersion >= format.firstDataVersion) {
        match = format;
      }
    }
    return match;
  }

  boolean biomePerBlock() {
    return this.biomePerBlock;
  }

  static boolean awaitsBiomes(final @NotNull CompoundTag chunk) {
    final @NotNull ListTag rerun =
        chunk.getCompoundOrEmpty("retrogen").getListOrEmpty("statuses_to_rerun");
    return chunk.getStringOr("status", "").equals("minecraft:noise_biomes")
        && rerun.contains(StringTag.valueOf("minecraft:biomes"))
        && !rerun.contains(StringTag.valueOf("minecraft:terrain"))
        && !rerun.contains(StringTag.valueOf("minecraft:features"));
  }

  @NotNull
  String status(final @NotNull CompoundTag chunk) {
    return awaitsBiomes(chunk)
        ? chunk.getCompoundOrEmpty("retrogen").getStringOr("target_status", "")
        : chunk.getStringOr(this.statusKey, "");
  }

  @NotNull
  String blockStateName(final @NotNull ListTag palette, final int index) {
    final @NotNull String name = this.palette.blockStateName(palette, index);
    return this.renamesToCurrent.getOrDefault(name, name);
  }

  private enum Palette {
    NAME_COMPOUNDS {
      @Override
      @NotNull
      String blockStateName(final @NotNull ListTag palette, final int index) {
        return palette.getCompound(index).flatMap(entry -> entry.getString("Name")).orElse("");
      }
    },
    IDS {
      @Override
      @NotNull
      String blockStateName(final @NotNull ListTag palette, final int index) {
        return palette
            .getString(index)
            .or(() -> palette.getCompound(index).flatMap(entry -> entry.getString("id")))
            .orElse("");
      }
    };

    abstract @NotNull String blockStateName(@NotNull ListTag palette, int index);
  }
}
