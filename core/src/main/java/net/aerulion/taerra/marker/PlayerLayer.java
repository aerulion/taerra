package net.aerulion.taerra.marker;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PlayerLayer {

  private final @NotNull String id;
  private final @NotNull String label;
  private final boolean shownByDefault;
  private final @NotNull Function<UUID, ? extends Collection<MapMarker>> provider;
  private final @NotNull Consumer<UUID> onRefresh;
  private final @NotNull Supplier<Logger> logger;

  PlayerLayer(
      final @NotNull String id,
      final @NotNull String label,
      final boolean shownByDefault,
      final @NotNull Function<UUID, ? extends Collection<MapMarker>> provider,
      final @NotNull Consumer<UUID> onRefresh,
      final @NotNull Supplier<Logger> logger) {
    super();
    this.id = id;
    this.label = label;
    this.shownByDefault = shownByDefault;
    this.provider = provider;
    this.onRefresh = onRefresh;
    this.logger = logger;
  }

  public @NotNull String id() {
    return this.id;
  }

  public @NotNull String label() {
    return this.label;
  }

  public boolean shownByDefault() {
    return this.shownByDefault;
  }

  public void refresh(final @NotNull UUID player) {
    this.onRefresh.accept(player);
  }

  public @NotNull List<MapMarker> markers(final @NotNull UUID player) {
    try {
      final @Nullable Collection<MapMarker> markers = this.provider.apply(player);
      return markers == null ? List.of() : List.copyOf(markers);
    } catch (final RuntimeException e) {
      this.logger
          .get()
          .log(Level.WARNING, "The TAERRA player layer " + this.id + " failed for " + player, e);
      return List.of();
    }
  }
}
