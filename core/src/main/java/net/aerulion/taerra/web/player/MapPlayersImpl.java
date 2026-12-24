package net.aerulion.taerra.web.player;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.aerulion.taerra.api.player.MapPlayers;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MapPlayersImpl implements MapPlayers {

  private final @NotNull Platform platform;
  private final @NotNull Map<UUID, Set<String>> hiddenBy = new ConcurrentHashMap<>();

  public MapPlayersImpl(final @NotNull Platform platform) {
    super();
    this.platform = platform;
  }

  @Override
  public void hide(final @NotNull String name, final @NotNull UUID player) {
    final @NotNull String owner = this.platform.owner(name);
    this.hiddenBy.compute(
        player,
        (_, owners) -> {
          final @NotNull Set<String> hiding = owners == null ? new HashSet<>() : owners;
          hiding.add(owner);
          return hiding;
        });
  }

  @Override
  public void show(final @NotNull String name, final @NotNull UUID player) {
    final @NotNull String owner = name.toLowerCase(Locale.ROOT);
    this.hiddenBy.computeIfPresent(player, (_, owners) -> without(owners, owner));
  }

  @Override
  public boolean hidden(final @NotNull UUID player) {
    if (this.hiddenBy.containsKey(player)) {
      return true;
    }
    final @Nullable ServerPlayer online = this.platform.server().getPlayerList().getPlayer(player);
    return online != null && hidden(online);
  }

  public boolean hidden(final @NotNull ServerPlayer player) {
    return this.hiddenBy.containsKey(player.getUUID())
        || !PlayerMapPayloadSerializer.shouldIncludePlayer(this.platform, player);
  }

  public void forget(final @NotNull String owner) {
    for (final @NotNull UUID player : Set.copyOf(this.hiddenBy.keySet())) {
      this.hiddenBy.computeIfPresent(player, (_, owners) -> without(owners, owner));
    }
  }

  private static @Nullable Set<String> without(
      final @NotNull Set<String> owners, final @NotNull String owner) {
    owners.remove(owner);
    return owners.isEmpty() ? null : owners;
  }
}
