package net.aerulion.taerra.mod.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MapSessionImplTest {

  private static @NotNull String base(final @NotNull String url) {
    final @NotNull JsonObject handshake = new JsonObject();
    handshake.addProperty("url", url);
    return MapSessionImpl.baseUrl(handshake);
  }

  @Test
  void aMapMayLiveUnderAPath() {
    assertEquals("https://example.com/map", base("https://example.com/map"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"file:///etc/hosts", "http://192.168.1.1/reboot?x=", "http://192.168.1.1/reboot#"})
  void aServerCannotAimTheModAtOtherAddresses(final @NotNull String url) {
    assertThrows(IllegalArgumentException.class, () -> base(url));
  }
}
