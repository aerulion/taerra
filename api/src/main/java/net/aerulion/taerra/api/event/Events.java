package net.aerulion.taerra.api.event;

import java.util.function.Consumer;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * The events TAERRA fires. Get it from {@link net.aerulion.taerra.api.TaerraApi#events()}. All
 * methods are thread safe.
 */
@ApiStatus.NonExtendable
public interface Events {

  /**
   * Listens to an event, or to every event of a kind: {@link
   * net.aerulion.taerra.api.event.region.RegionEvent} hears all region events, and {@link
   * TaerraEvent} hears everything.
   *
   * <p>The listener runs on the server thread, in the order listeners were added. It stops when you
   * cancel the subscription, when your plugin is disabled and when TAERRA stops.
   *
   * @param owner your plugin's name or your mod's id
   * @param type the event, or the kind of events
   * @param listener what to do with each event
   * @param <E> the event, or the kind of events
   * @return the subscription, to stop listening earlier
   * @throws IllegalArgumentException if the owner is not installed
   */
  <E extends TaerraEvent> @NotNull Subscription on(
      @NotNull String owner, @NotNull Class<E> type, @NotNull Consumer<? super E> listener);

  /** A listener that was added. */
  @ApiStatus.NonExtendable
  interface Subscription {

    /** Stops the listener. Does nothing if it already stopped. */
    void cancel();
  }
}
