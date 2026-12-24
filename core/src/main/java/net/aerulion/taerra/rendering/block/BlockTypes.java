package net.aerulion.taerra.rendering.block;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BlockTypes {

  private static final @NotNull Object2IntOpenHashMap<String> IDS_BY_KEY =
      new Object2IntOpenHashMap<>();
  private static final @NotNull Reference2IntOpenHashMap<Block> IDS =
      new Reference2IntOpenHashMap<>();
  private static final Block @NotNull [] BY_ID;

  public static final int NONE = -1;
  public static final int AIR;

  static {
    final @NotNull List<Block> blocks = new ArrayList<>();
    BuiltInRegistries.BLOCK.forEach(blocks::add);
    BY_ID = blocks.toArray(Block[]::new);
    for (int id = 0; id < BY_ID.length; id++) {
      final @NotNull Block block = BY_ID[id];
      final @NotNull String namespacedKey = name(block);
      IDS_BY_KEY.put(namespacedKey, id);
      final int separatorIndex = namespacedKey.indexOf(':');
      if (separatorIndex >= 0 && separatorIndex < namespacedKey.length() - 1) {
        IDS_BY_KEY.put(namespacedKey.substring(separatorIndex + 1), id);
      }
      IDS.put(block, id);
    }
    AIR = IDS.getInt(Blocks.AIR);
    IDS.defaultReturnValue(AIR);
    IDS_BY_KEY.defaultReturnValue(-1);
  }

  private BlockTypes() {
    super();
  }

  public static @Nullable Block byKey(final @NotNull String key) {
    final int id = IDS_BY_KEY.getInt(key);
    return id < 0 ? null : BY_ID[id];
  }

  public static int count() {
    return BY_ID.length;
  }

  public static int id(final @NotNull Block block) {
    return IDS.getInt(block);
  }

  public static int idByName(final @NotNull String name) {
    final int id = IDS_BY_KEY.getInt(name);
    return id < 0 ? AIR : id;
  }

  public static @NotNull Block byId(final int id) {
    return BY_ID[id];
  }

  public static @NotNull String name(final @NotNull Block block) {
    return BuiltInRegistries.BLOCK.getKey(block).toString();
  }

  public static boolean isAir(final @NotNull Block block) {
    return block.defaultBlockState().isAir();
  }
}
