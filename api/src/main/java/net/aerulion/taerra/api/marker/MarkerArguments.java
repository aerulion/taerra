package net.aerulion.taerra.api.marker;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.aerulion.taerra.api.Position;
import org.jetbrains.annotations.NotNull;

final class MarkerArguments {

  private static final @NotNull Pattern KEY = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/_.-]+");

  private MarkerArguments() {
    super();
  }

  static @NotNull String key(final @NotNull String key) {
    if (!KEY.matcher(key).matches()) {
      throw new IllegalArgumentException("Not a key like minecraft:overworld: " + key);
    }
    return key;
  }

  static @NotNull Map<String, String> orderedCopy(final @NotNull Map<String, String> details) {
    return Collections.unmodifiableMap(new LinkedHashMap<>(details));
  }

  static @NotNull List<Position> copy(
      final @NotNull List<Position> points, final int minimum, final @NotNull String what) {
    if (points.size() < minimum) {
      throw new IllegalArgumentException(
          what + " needs at least " + minimum + " points, got " + points.size());
    }
    return List.copyOf(points);
  }
}
