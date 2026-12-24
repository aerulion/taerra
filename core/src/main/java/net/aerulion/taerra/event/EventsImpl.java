package net.aerulion.taerra.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.aerulion.taerra.api.event.Events;
import net.aerulion.taerra.api.event.TaerraEvent;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.MainThread;
import org.jetbrains.annotations.NotNull;

public final class EventsImpl implements Events {

  private final @NotNull Platform platform;
  private final @NotNull List<Listener<?>> listeners = new CopyOnWriteArrayList<>();

  public EventsImpl(final @NotNull Platform platform) {
    super();
    this.platform = platform;
  }

  @Override
  public <E extends TaerraEvent> @NotNull Subscription on(
      final @NotNull String owner,
      final @NotNull Class<E> type,
      final @NotNull Consumer<? super E> listener) {
    final @NotNull Listener<E> added = new Listener<>(this.platform.owner(owner), type, listener);
    this.listeners.add(added);
    return () -> this.listeners.remove(added);
  }

  public void fire(final @NotNull TaerraEvent event) {
    if (!this.listeners.isEmpty()) {
      MainThread.run(
          this.platform, () -> this.listeners.forEach(listener -> call(listener, event)));
    }
  }

  private <E extends TaerraEvent> void call(
      final @NotNull Listener<E> listener, final @NotNull TaerraEvent event) {
    if (!listener.type.isInstance(event)) {
      return;
    }
    try {
      listener.action.accept(listener.type.cast(event));
    } catch (final RuntimeException | LinkageError e) {
      this.platform
          .logger()
          .log(
              Level.SEVERE,
              listener.owner + " failed to handle " + event.getClass().getSimpleName(),
              e);
    }
  }

  public void forget(final @NotNull String owner) {
    this.listeners.removeIf(listener -> listener.owner.equals(owner));
  }

  public void stop() {
    this.listeners.clear();
  }

  private static final class Listener<E extends TaerraEvent> {

    private final @NotNull String owner;
    private final @NotNull Class<E> type;
    private final @NotNull Consumer<? super E> action;

    private Listener(
        final @NotNull String owner,
        final @NotNull Class<E> type,
        final @NotNull Consumer<? super E> action) {
      super();
      this.owner = owner;
      this.type = type;
      this.action = action;
    }
  }
}
