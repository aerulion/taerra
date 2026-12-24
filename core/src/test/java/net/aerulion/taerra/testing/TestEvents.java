package net.aerulion.taerra.testing;

import java.util.ArrayList;
import java.util.List;
import net.aerulion.taerra.api.event.waypoint.WaypointChangeEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointCreateEvent;
import net.aerulion.taerra.api.event.waypoint.WaypointEvent;
import net.aerulion.taerra.event.EventsImpl;
import org.jetbrains.annotations.NotNull;

public final class TestEvents {

  private TestEvents() {
    super();
  }

  public static @NotNull List<String> waypoints(final @NotNull EventsImpl events) {
    final @NotNull List<String> fired = new ArrayList<>();
    events.on("test", WaypointEvent.class, event -> fired.add(describe(event)));
    return fired;
  }

  private static @NotNull String describe(final @NotNull WaypointEvent event) {
    final @NotNull String what =
        switch (event) {
          case final @NotNull WaypointCreateEvent _ -> "created ";
          case final @NotNull WaypointChangeEvent _ -> "changed ";
          default -> "deleted ";
        };
    return what
        + event.waypoint().label()
        + " "
        + (event.owner() == null ? "shared" : event.owner());
  }
}
