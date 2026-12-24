package net.aerulion.taerra.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Holds the API of the running TAERRA. Only TAERRA uses it; start at {@link TaerraApi}. */
@ApiStatus.Internal
public final class ApiProvider {

  private static final @NotNull List<Consumer<? super TaerraApi>> LISTENERS = new ArrayList<>();
  private static @Nullable TaerraApi running;

  private ApiProvider() {
    super();
  }

  static synchronized @Nullable TaerraApi running() {
    return running;
  }

  static void onStart(final @NotNull Consumer<? super TaerraApi> listener) {
    final @Nullable TaerraApi api;
    synchronized (ApiProvider.class) {
      LISTENERS.add(listener);
      api = running;
    }
    if (api != null) {
      listener.accept(api);
    }
  }

  /**
   * Makes the API available and hands it to everyone who waits for it.
   *
   * @param api the API of the TAERRA that started
   * @param logger where a failing listener is reported
   */
  public static void start(final @NotNull TaerraApi api, final @NotNull Logger logger) {
    final @NotNull List<Consumer<? super TaerraApi>> listeners;
    synchronized (ApiProvider.class) {
      running = api;
      listeners = List.copyOf(LISTENERS);
    }
    for (final @NotNull Consumer<? super TaerraApi> listener : listeners) {
      try {
        listener.accept(api);
      } catch (final RuntimeException | LinkageError e) {
        logger.log(
            Level.SEVERE, "A listener of TaerraApi.onStart failed: " + listener.getClass(), e);
      }
    }
  }

  /**
   * Withdraws the API.
   *
   * @param api the API of the TAERRA that stops
   */
  public static synchronized void stop(final @NotNull TaerraApi api) {
    if (running == api) {
      running = null;
    }
  }
}
