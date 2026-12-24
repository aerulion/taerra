package net.aerulion.taerra.platform;

import java.util.Collection;
import java.util.List;
import net.aerulion.taerra.model.WorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperWorlds {

  private PaperWorlds() {
    super();
  }

  public static @NotNull String id(final @NotNull World world) {
    return world.getKey().asString();
  }

  public static @Nullable World resolve(final @NotNull String id) {
    final @Nullable NamespacedKey key = NamespacedKey.fromString(id);
    return key == null ? null : Bukkit.getWorld(key);
  }

  public static @NotNull String displayName(final @NotNull NamespacedKey key) {
    return WorldKeys.displayName(key.getKey());
  }

  public static @NotNull ServerPlayer player(final @NotNull Player player) {
    return ((CraftPlayer) player).getHandle();
  }

  public static @NotNull ServerLevel level(final @NotNull World world) {
    return ((CraftWorld) world).getHandle();
  }

  public static @NotNull List<BlockPos> positions(
      final @NotNull Collection<? extends Block> blocks) {
    return blocks.stream()
        .map(block -> new BlockPos(block.getX(), block.getY(), block.getZ()))
        .toList();
  }
}
