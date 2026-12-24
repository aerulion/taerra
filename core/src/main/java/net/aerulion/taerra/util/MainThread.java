package net.aerulion.taerra.util;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.aerulion.taerra.platform.Platform;
import org.jetbrains.annotations.NotNull;

public final class MainThread {

  private MainThread() {
    super();
  }

  public static void run(final @NotNull Platform platform, final @NotNull Runnable task) {
    if (platform.onMainThread()) {
      task.run();
    } else {
      platform.runSync(task);
    }
  }

  public static <T> @NotNull CompletableFuture<T> supply(
      final @NotNull Platform platform, final @NotNull Supplier<T> task) {
    final @NotNull CompletableFuture<T> result = new CompletableFuture<>();
    platform.runSync(() -> {
      try {
        result.complete(task.get());
      } catch (final RuntimeException e) {
        result.completeExceptionally(e);
      }
    });
    return result;
  }

  public static <T> @NotNull CompletableFuture<T> compose(
      final @NotNull Platform platform, final @NotNull Supplier<CompletableFuture<T>> task) {
    return supply(platform, task).thenCompose(future -> future);
  }
}
