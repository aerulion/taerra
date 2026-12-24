package net.aerulion.taerra.util;

import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Keys {

  private Keys() {
    super();
  }

  @Contract("null -> null")
  public static @Nullable String of(final @Nullable String key) {
    final @Nullable Identifier parsed =
        key == null || key.isEmpty() ? null : Identifier.tryParse(key);
    return parsed == null ? null : parsed.toString();
  }

  public static @NotNull String require(final @NotNull String key) {
    if (!key.equals(of(key))) {
      throw new IllegalArgumentException("Not a key like minecraft:overworld: " + key);
    }
    return key;
  }

  public static @NotNull String builtInIcon(final @NotNull String name) {
    return "taerra:" + name;
  }
}
