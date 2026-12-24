package net.aerulion.taerra.rendering.queue;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import net.aerulion.taerra.model.TileCoordinate;
import net.aerulion.taerra.platform.Platform;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ChangeBufferImpl implements ChangeBuffer {

  private final @NotNull Platform platform;
  private final @NotNull RenderQueue renderQueue;
  private final @NotNull Set<TileCoordinate> pending;
  private final @NotNull ScheduledExecutorService scheduler;
  private volatile long intervalSeconds;
  private @Nullable ScheduledFuture<?> flushing;

  public ChangeBufferImpl(
      final @NotNull Platform platform,
      final @NotNull RenderQueue renderQueue,
      final long intervalSeconds) {
    super();
    this.platform = platform;
    this.renderQueue = renderQueue;
    this.intervalSeconds = intervalSeconds;
    this.pending = ConcurrentHashMap.newKeySet();
    this.scheduler =
        Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("Taerra-Changes").daemon().factory());
  }

  private boolean isBuffering() {
    return this.intervalSeconds > 0L;
  }

  @Override
  public void add(final @NotNull Collection<TileCoordinate> tiles) {
    if (tiles.isEmpty()) {
      return;
    }
    if (!isBuffering()) {
      this.renderQueue.enqueueAll(tiles, RenderPriority.LIVE_ZOOM_0);
      return;
    }
    this.pending.addAll(tiles);
  }

  @Override
  public int discard() {
    final int discarded = this.pending.size();
    this.pending.clear();
    return discarded;
  }

  @Override
  public synchronized void start() {
    if (!isBuffering()) {
      this.platform.logger().info("Rendering world changes as they happen");
      return;
    }

    this.flushing =
        this.scheduler.scheduleWithFixedDelay(
            () -> {
              try {
                flush();
              } catch (final Throwable e) {
                this.platform
                    .logger()
                    .log(Level.WARNING, "Failed to queue world changes: " + e.getMessage(), e);
              }
            },
            this.intervalSeconds,
            this.intervalSeconds,
            TimeUnit.SECONDS);

    this.platform.logger().info("Rendering world changes every " + this.intervalSeconds + "s");
  }

  @Override
  public void stop() {
    this.scheduler.shutdownNow();
    flush();
  }

  private void flush() {
    if (this.pending.isEmpty()) {
      return;
    }

    final @NotNull List<TileCoordinate> batch = List.copyOf(this.pending);
    this.pending.removeAll(batch);
    this.renderQueue.enqueueAll(batch, RenderPriority.LIVE_ZOOM_0);
  }

  @Override
  public synchronized void setInterval(final long intervalSeconds) {
    if (this.flushing != null) {
      this.flushing.cancel(false);
      this.flushing = null;
    }
    this.intervalSeconds = intervalSeconds;
    flush();
    start();
  }
}
