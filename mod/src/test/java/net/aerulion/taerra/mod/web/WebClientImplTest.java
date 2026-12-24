package net.aerulion.taerra.mod.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPOutputStream;
import net.aerulion.taerra.mod.web.TestServer.Answer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

class WebClientImplTest {

  @Test
  void gunzipRestoresTheBody() throws Exception {
    final byte @NotNull [] json =
        "[{\"name\":\"world\"}]".repeat(100).getBytes(StandardCharsets.UTF_8);
    final @NotNull ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (final @NotNull GZIPOutputStream gzip = new GZIPOutputStream(out)) {
      gzip.write(json);
    }
    assertArrayEquals(json, WebClientImpl.gunzip(out.toByteArray()));
  }

  private static @NotNull Answer json(final @NotNull String text) {
    return new Answer(200, text.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void anOlderAnswerNeverReplacesANewerOne() throws Exception {
    try (final @NotNull TestServer server = new TestServer()) {
      final @NotNull List<String> seen = new ArrayList<>();
      server.client().<String>json("/api/x", String.class, seen::add);
      final @NotNull CompletableFuture<Answer> first = server.request();
      server.client().<String>json("/api/x", String.class, seen::add);
      server.request().complete(json("\"new\""));
      server.runNext();
      first.complete(json("\"old\""));
      server.runNext();
      assertEquals(List.of("new"), seen);
    }
  }

  @Test
  void aFailedLoadIsRetriedButARefusedOneIsNot() throws Exception {
    try (final @NotNull TestServer server = new TestServer()) {
      final @NotNull List<String> seen = new ArrayList<>();
      server.client().<String>json("/api/x", String.class, seen::add);
      server.request().complete(new Answer(503, new byte[] {'x'}));
      server.runNext();
      server.runNext();
      server.request().complete(json("\"back\""));
      server.runNext();
      assertEquals(List.of("back"), seen);

      server.client().<String>json("/api/y", String.class, seen::add);
      server.request().complete(new Answer(403, new byte[] {'x'}));
      server.runNext();
      assertTrue(server.idle());
    }
  }

  @Test
  void aMovedClientAsksTheNewAddress() throws Exception {
    try (final @NotNull TestServer old = new TestServer();
        final @NotNull TestServer moved = new TestServer()) {
      final @NotNull List<String> seen = new ArrayList<>();
      old.client().move(moved.client().base(), null);
      old.client().<String>json("/api/x", String.class, seen::add);
      moved.request().complete(json("\"moved\""));
      old.runNext();
      assertEquals(List.of("moved"), seen);
      assertTrue(old.idle());
    }
  }
}
