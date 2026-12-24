package net.aerulion.taerra.web.auth;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PlayerGrants {

  private static final long REFRESH_TICKS = 20L;

  private PlayerGrants() {
    super();
  }

  public static @NotNull Set<String> of(
      final @NotNull Platform platform,
      final @NotNull ServerPlayer player,
      final @NotNull TaerraConfig config) {
    return Stream.concat(
            WebGrants.nodes(config).filter(node -> platform.has(player, node)),
            platform.hasMod(player) ? Stream.of(WebGrants.MOD) : Stream.empty())
        .collect(Collectors.toUnmodifiableSet());
  }

  public static void start(
      final @NotNull Platform platform,
      final @NotNull TaerraConfig config,
      final @NotNull WebSessions sessions) {
    platform.repeat(
        () -> {
          final @NotNull PlayerList players = platform.server().getPlayerList();
          final @NotNull Map<UUID, Set<String>> granted = new HashMap<>();
          for (final @NotNull UUID uuid : sessions.accounts()) {
            final @Nullable ServerPlayer player = players.getPlayer(uuid);
            if (player != null) {
              granted.put(uuid, of(platform, player, config));
            } else if (players.getBans().isBanned(new NameAndId(uuid, ""))) {
              sessions.endAll(uuid);
            } else {
              sessions.revoke(uuid, WebGrants.MOD);
            }
          }
          sessions.grant(granted);
        },
        REFRESH_TICKS,
        REFRESH_TICKS);
  }
}
