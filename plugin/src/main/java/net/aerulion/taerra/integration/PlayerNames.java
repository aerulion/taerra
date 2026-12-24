package net.aerulion.taerra.integration;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class PlayerNames {

  private static final @NotNull Cache<UUID, Optional<String>> NAMES =
      Caffeine.newBuilder().expireAfterWrite(1L, TimeUnit.HOURS).build();

  private PlayerNames() {
    super();
  }

  static @Nullable String of(final @NotNull UUID player) {
    return NAMES
        .get(player, uuid -> Optional.ofNullable(Bukkit.getOfflinePlayer(uuid).getName()))
        .orElse(null);
  }
}
