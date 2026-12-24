package net.aerulion.taerra.web.player;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.UUID;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MapPlayersImplTest {

  private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

  private static void assertAsksTheServer(final @NotNull MapPlayersImpl players) {
    assertThrows(UnsupportedOperationException.class, () -> players.hidden(ALEX));
  }

  @Test
  @DisplayName("a player stays hidden while any plugin hides them, until it shows them or stops")
  void hiddenWhileAnyPluginHides() {
    final @NotNull MapPlayersImpl players =
        new MapPlayersImpl(new TestPlatform(new File("unused")));
    assertAsksTheServer(players);

    players.hide("Vanish", ALEX);
    players.hide("Arena", ALEX);
    players.show("vanish", ALEX);
    assertTrue(players.hidden(ALEX));

    players.forget("arena");
    assertAsksTheServer(players);
    assertThrows(IllegalArgumentException.class, () -> players.hide(TestPlatform.MISSING, ALEX));
  }
}
