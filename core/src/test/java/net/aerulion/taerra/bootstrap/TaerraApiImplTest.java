package net.aerulion.taerra.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaerraApiImplTest {

  @TempDir Path folder;

  @Test
  @DisplayName("map links open the public address on a world or a block, as the web map reads them")
  void mapLinks() {
    final @NotNull TestPlatform platform = new TestPlatform(this.folder.toFile());
    platform.config().set("web.public-url", "https://map.example.com/");
    final @NotNull TaerraApiImpl api =
        new TaerraApiImpl(
            platform, null, null, null, null, null, null, null, new WebSettings(platform), null);
    final @NotNull String nether = "minecraft:the_nether";

    assertEquals("https://map.example.com", api.mapUrl());
    assertEquals("https://map.example.com/#world=minecraft%3Athe_nether", api.mapUrl(nether));
    assertEquals(
        "https://map.example.com/#world=minecraft%3Athe_nether&x=-13&z=7&y=64",
        api.mapUrl(nether, new Position(-12.5, 64.2, 7.9)));
    assertThrows(IllegalArgumentException.class, () -> api.mapUrl("The Nether"));
  }
}
