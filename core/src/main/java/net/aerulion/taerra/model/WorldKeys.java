package net.aerulion.taerra.model;

import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldKeys {

  private WorldKeys() {
    super();
  }

  public static @NotNull String id(final @NotNull ServerLevel level) {
    return level.dimension().identifier().toString();
  }

  public static @Nullable ServerLevel resolve(
      final @NotNull MinecraftServer server, final @NotNull String id) {
    final @Nullable Identifier key = Identifier.tryParse(id);
    return key == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, key));
  }

  public static @NotNull String displayName(final @NotNull String path) {
    final @NotNull StringBuilder name = new StringBuilder();
    for (final @NotNull String word : path.split("[_/]+")) {
      if (word.isEmpty()) {
        continue;
      }
      if (!name.isEmpty()) {
        name.append(' ');
      }
      name.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
    }
    return name.toString();
  }
}
