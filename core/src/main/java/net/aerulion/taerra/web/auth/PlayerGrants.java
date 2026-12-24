package net.aerulion.taerra.web.auth;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.permission.TaerraPermission;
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
    final @NotNull Set<String> granted =
        WebGrants.nodes(config)
            .filter(node -> platform.has(player, node))
            .collect(Collectors.toCollection(HashSet::new));
    if (platform.hasMod(player)) {
      granted.add(WebGrants.MOD);
    }
    if (platform.server().getPlayerList().isOp(player.nameAndId())) {
      granted.add(WebGrants.OPERATOR);
    }
    return Set.copyOf(granted);
  }

  static @NotNull Set<String> offline(final @NotNull Set<String> granted, final boolean operator) {
    final @NotNull Set<String> kept = new HashSet<>(granted);
    kept.remove(WebGrants.MOD);
    if (operator) {
      kept.add(WebGrants.OPERATOR);
    } else if (granted.contains(WebGrants.OPERATOR)) {
      kept.removeIf(node -> TaerraPermission.holders(node) != TaerraPermission.Holders.EVERYONE);
    }
    return Set.copyOf(kept);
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
              continue;
            }
            final @NotNull NameAndId id = new NameAndId(uuid, "");
            if (players.getBans().isBanned(id)) {
              sessions.endAll(uuid);
            } else {
              sessions.regrant(uuid, held -> offline(held, players.isOp(id)));
            }
          }
          sessions.grant(granted);
        },
        REFRESH_TICKS,
        REFRESH_TICKS);
  }
}
