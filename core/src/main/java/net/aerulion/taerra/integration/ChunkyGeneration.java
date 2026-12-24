package net.aerulion.taerra.integration;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.popcraft.chunky.ChunkyProvider;
import org.popcraft.chunky.api.ChunkyAPI;

public final class ChunkyGeneration implements Predicate<ServerLevel> {

  private static final long CHECK_INTERVAL_TICKS = 20L;

  private final @NotNull Platform platform;
  private final @NotNull ChunkyAPI chunky;
  private final @NotNull Function<ServerLevel, String> name;
  private final @NotNull Map<ServerLevel, Integer> skipped = new HashMap<>();

  private ChunkyGeneration(
      final @NotNull Platform platform,
      final @NotNull ChunkyAPI chunky,
      final @NotNull Function<ServerLevel, String> name) {
    super();
    this.platform = platform;
    this.chunky = chunky;
    this.name = name;
  }

  public static @NotNull Predicate<ServerLevel> start(
      final @NotNull Platform platform, final @NotNull Function<ServerLevel, String> name) {
    final @NotNull ChunkyGeneration generation =
        new ChunkyGeneration(platform, ChunkyProvider.get().getApi(), name);
    platform.repeat(generation::check, CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
    return generation;
  }

  @Override
  public boolean test(final @NotNull ServerLevel level) {
    if (!this.chunky.isRunning(this.name.apply(level))) {
      return false;
    }
    this.skipped.merge(level, 1, Integer::sum);
    return true;
  }

  private void check() {
    this.skipped
        .entrySet()
        .removeIf(entry -> {
          if (this.chunky.isRunning(this.name.apply(entry.getKey()))) {
            return false;
          }
          final @NotNull Component message =
              Messages.renderSuggestion(WorldKeys.id(entry.getKey()), entry.getValue());
          for (final @NotNull ServerPlayer player :
              this.platform.server().getPlayerList().getPlayers()) {
            if (this.platform.has(player, TaerraPermission.RENDER_WORLD.node())) {
              this.platform.audience(player.getUUID()).sendMessage(message);
            }
          }
          this.platform
              .sender(this.platform.server().createCommandSourceStack())
              .audience()
              .sendMessage(message);
          return true;
        });
  }
}
