package net.aerulion.taerra.mod.pick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.aerulion.taerra.mod.tile.TileKey;
import net.aerulion.taerra.mod.web.TestServer;
import net.aerulion.taerra.mod.web.TestServer.Answer;
import net.aerulion.taerra.mod.web.model.MapConfig;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

class PickCacheImplTest {

  private static final MapConfig CONFIG =
      new MapConfig(4, 3, new MapConfig.Isometric(4, 3, 8), null, null);

  private static @NotNull PickCache picks(final @NotNull TestServer server) {
    return new PickCacheImpl(server.client(), () -> CONFIG, _ -> Set.of());
  }

  @Test
  void aChangeDuringTheLoadLoadsAgain() throws Exception {
    try (final @NotNull TestServer server = new TestServer()) {
      final @NotNull PickCache picks = picks(server);
      assertNull(picks.surface("w", 0, 1));
      final @NotNull CompletableFuture<Answer> first = server.request();
      picks.refresh(new TileKey("w", false, 0, 3, 0, 0));
      first.complete(new Answer(200, PickBufferTest.encode()));
      server.runNext();
      assertEquals(OptionalInt.of(65), picks.surface("w", 0, 1));
      server.request().complete(new Answer(200, PickBufferTest.encode()));
      server.runNext();
      assertEquals(OptionalInt.of(65), picks.surface("w", 0, 1));
      assertTrue(server.idle());
    }
  }

  @Test
  void aFailureWaitsBeforeTheNextTry() throws Exception {
    try (final @NotNull TestServer server = new TestServer()) {
      final @NotNull PickCache picks = picks(server);
      picks.surface("w", 0, 0);
      server.request().complete(new Answer(503, new byte[] {'x'}));
      server.runNext();
      assertNull(picks.surface("w", 0, 0));
      assertTrue(server.idle());
    }
  }
}
