package net.aerulion.taerra.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.event.Events;
import net.aerulion.taerra.api.event.TaerraEvent;
import net.aerulion.taerra.api.event.web.WebLoginEvent;
import net.aerulion.taerra.api.event.web.WebSessionEvent;
import net.aerulion.taerra.api.event.web.WebTeleportEvent;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventsImplTest {

  private static final @NotNull TaerraEvent LOGIN =
      new WebLoginEvent(new UUID(0, 10), false, null, null);
  private static final @NotNull TaerraEvent TELEPORT =
      new WebTeleportEvent(new UUID(0, 10), "minecraft:overworld", new Position(0, 64, 0));

  private final EventsImpl events = new EventsImpl(new TestPlatform(new File("unused")));
  private final List<String> heard = new ArrayList<>();

  @Test
  @DisplayName("a listener hears its event and every event of its kind, in the order they came")
  void listensToKinds() {
    this.events.on("shops", WebSessionEvent.class, _ -> this.heard.add("session"));
    this.events.on("shops", TaerraEvent.class, _ -> this.heard.add("any"));

    this.events.fire(LOGIN);
    this.events.fire(TELEPORT);

    assertEquals(List.of("session", "any", "any"), this.heard);
  }

  @Test
  @DisplayName("a listener that fails does not keep the event from the others")
  void failuresStayAlone() {
    this.events.on(
        "shops",
        TaerraEvent.class,
        _ -> {
          throw new IllegalStateException("expected by the test");
        });
    this.events.on("shops", TaerraEvent.class, _ -> this.heard.add("next"));

    this.events.fire(LOGIN);

    assertEquals(List.of("next"), this.heard);
  }

  @Test
  @DisplayName("a listener stops when cancelled, or with its owner in any case")
  void listenersStop() {
    final @NotNull Events.Subscription first =
        this.events.on("Shops", TaerraEvent.class, _ -> this.heard.add("first"));
    this.events.on("Shops", TaerraEvent.class, _ -> this.heard.add("second"));
    this.events.on("towns", TaerraEvent.class, _ -> this.heard.add("third"));

    first.cancel();
    first.cancel();
    this.events.fire(LOGIN);
    this.events.forget("shops");
    this.events.fire(LOGIN);

    assertEquals(List.of("second", "third", "third"), this.heard);
    assertThrows(
        IllegalArgumentException.class,
        () -> this.events.on(TestPlatform.MISSING, TaerraEvent.class, _ -> {}));
  }
}
