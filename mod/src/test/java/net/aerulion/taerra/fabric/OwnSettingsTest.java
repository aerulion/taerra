package net.aerulion.taerra.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.aerulion.taerra.yaml.YamlFile;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OwnSettingsTest {

  private static @NotNull YamlFile reachingOut() {
    final @NotNull YamlFile config = new YamlFile();
    config.set("web.host", "0.0.0.0");
    config.set("web.public-url", "https://map.example.com");
    config.set("storage.type", "mariadb");
    config.set("storage.database.host", "db.example.com");
    return config;
  }

  @Test
  @DisplayName("a world that came from elsewhere stays on this machine")
  void foreign(@TempDir final @NotNull Path folder) throws IOException {
    final @NotNull YamlFile config = reachingOut();
    assertEquals(
        Set.of("web.host", "web.public-url", "storage.type", "storage.database.host"),
        Set.copyOf(new OwnSettings(folder.resolve("own"), "My. World").resetForeign(config)));
    assertEquals("127.0.0.1", config.getString("web.host", "?"));
    assertEquals("", config.getString("web.public-url", "?"));
    assertEquals("files", config.getString("storage.type", "?"));
    assertEquals("localhost", config.getString("storage.database.host", "?"));
  }

  @Test
  @DisplayName("what was set here is kept, for that world and value only")
  void own(@TempDir final @NotNull Path folder) throws IOException {
    final @NotNull Path file = folder.resolve("config").resolve("own");
    final @NotNull OwnSettings own = new OwnSettings(file, "My. World");
    own.remember(reachingOut());
    assertEquals(List.of(), own.resetForeign(reachingOut()));
    assertEquals(4, new OwnSettings(file, "Other").resetForeign(reachingOut()).size());
    final @NotNull YamlFile changed = reachingOut();
    changed.set("web.public-url", "https://other.example.com");
    assertEquals(List.of("web.public-url"), own.resetForeign(changed));
  }

  @Test
  @DisplayName("a damaged record counts as nothing set here")
  void damaged(@TempDir final @NotNull Path folder) throws IOException {
    final @NotNull Path file = Files.writeString(folder.resolve("own"), "World/web.host=\\uZZZZ");
    assertEquals(4, new OwnSettings(file, "World").resetForeign(reachingOut()).size());
  }

  @Test
  @DisplayName("a world with local settings leaves no file behind")
  void local(@TempDir final @NotNull Path folder) throws IOException {
    final @NotNull Path file = folder.resolve("own");
    final @NotNull OwnSettings own = new OwnSettings(file, "World");
    own.remember(new YamlFile());
    assertFalse(Files.exists(file));
  }
}
