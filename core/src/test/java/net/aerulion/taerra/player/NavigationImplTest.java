package net.aerulion.taerra.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NavigationImplTest {

  private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

  @TempDir Path folder;

  @Test
  @DisplayName("a plugin's target is saved and sent to the player, a bad label refused")
  void setsAndClears() {
    final @NotNull Preferences preferences =
        new Preferences(new PlayerFiles(new TestPlatform(this.folder.toFile())));
    final @NotNull List<Navigation> sent = new ArrayList<>();
    preferences.onNavigation((player, target) -> sent.add(target));
    final @NotNull NavigationImpl navigation = new NavigationImpl(preferences);
    final @NotNull String world = "minecraft:overworld";

    navigation.set(ALEX, "Quest: the tower", world, new Position(10.5, 70, -3.5), 0xFF0000);
    final @NotNull Navigation expected =
        new Navigation(
            "Quest: the tower", "minecraft:overworld", 10.5, 70.0, -3.5, "#ff0000", null);
    assertEquals(expected, preferences.navigation(ALEX));

    assertThrows(
        IllegalArgumentException.class,
        () -> navigation.set(ALEX, "<b>", world, new Position(0, 0, 0), 0xFF0000));
    assertThrows(
        IllegalArgumentException.class,
        () -> navigation.set(ALEX, "Quest", "world", new Position(0, 0, 0), 0xFF0000));
    navigation.clear(ALEX);
    assertNull(preferences.navigation(ALEX));
    assertEquals(2, sent.size());
    assertEquals(expected, sent.getFirst());
  }
}
