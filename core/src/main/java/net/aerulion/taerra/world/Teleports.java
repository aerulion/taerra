package net.aerulion.taerra.world;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.event.web.WebTeleportEvent;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.MainThread;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Teleports {

  private final @NotNull Platform platform;
  private final @NotNull EventsImpl events;

  public Teleports(final @NotNull Platform platform, final @NotNull EventsImpl events) {
    super();
    this.platform = platform;
    this.events = events;
  }

  public @NotNull CompletableFuture<Outcome> teleport(
      final @NotNull UUID uuid,
      final @NotNull String worldName,
      final int x,
      final @Nullable Integer y,
      final int z,
      final boolean announce) {
    return MainThread.compose(
            this.platform,
            () -> {
              final @Nullable ServerPlayer player =
                  this.platform.server().getPlayerList().getPlayer(uuid);
              final @Nullable ServerLevel world =
                  WorldKeys.resolve(this.platform.server(), worldName);
              if (player == null) {
                return CompletableFuture.completedFuture(Outcome.OFFLINE);
              }
              if (!this.platform.has(player, TaerraPermission.TELEPORT.node()) || world == null) {
                return CompletableFuture.completedFuture(Outcome.FORBIDDEN);
              }
              if (!Bounds.of(world).inside(x, z)) {
                return CompletableFuture.completedFuture(Outcome.OUTSIDE_BORDER);
              }
              return WorldPositions.clearY(this.platform, world, x, y, z)
                  .thenCompose(feet ->
                      move(player, world, new Vec3(x + .5, feet, z + .5))
                          .thenApply(teleported -> {
                            if (teleported && announce) {
                              this.platform
                                  .audience(uuid)
                                  .sendMessage(
                                      Messages.webTeleport(
                                          x + " " + feet + " " + z, WorldKeys.id(world)));
                            }
                            return teleported ? Outcome.TELEPORTED : Outcome.REFUSED;
                          }));
            })
        .exceptionally(_ -> Outcome.FAILED);
  }

  private @NotNull CompletableFuture<Boolean> move(
      final @NotNull ServerPlayer player,
      final @NotNull ServerLevel world,
      final @NotNull Vec3 to) {
    final @NotNull WebTeleportEvent event =
        new WebTeleportEvent(
            player.getUUID(), WorldKeys.id(world), new Position(to.x(), to.y(), to.z()));
    this.events.fire(event);
    return event.isCancelled()
        ? CompletableFuture.completedFuture(false)
        : this.platform.teleport(player, world, to);
  }

  public enum Outcome {
    TELEPORTED,
    OFFLINE,
    FORBIDDEN,
    OUTSIDE_BORDER,
    REFUSED,
    FAILED
  }
}
