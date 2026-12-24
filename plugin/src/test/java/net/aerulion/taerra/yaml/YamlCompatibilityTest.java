package net.aerulion.taerra.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class YamlCompatibilityTest {

  private static @NotNull String shippedConfig() throws IOException {
    try (final InputStream input =
        YamlCompatibilityTest.class.getClassLoader().getResourceAsStream("config.yml")) {
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static void assertSameSaved(
      final @NotNull String text, final @NotNull Map<String, Object> changes)
      throws InvalidConfigurationException {
    final YamlConfiguration bukkit = new YamlConfiguration();
    bukkit.loadFromString(text);
    final YamlFile own = YamlFile.parse(text);
    changes.forEach(bukkit::set);
    changes.forEach(own::set);

    assertEquals(bukkit.saveToString(), own.saveToString());
  }

  @Test
  @DisplayName("config.yml is saved as Bukkit saved it, comments and all")
  void savesTheConfigLikeBukkit() throws IOException, InvalidConfigurationException {
    assertSameSaved(shippedConfig(), Map.of());

    final Map<String, Object> changes = new LinkedHashMap<>();
    changes.put("web.port", 9000);
    changes.put("web.name", "Müller's: \"Server\" #1");
    changes.put("worlds", List.of("minecraft:overworld", "minecraft:the_nether"));
    changes.put("world-names", new TreeMap<>(Map.of("minecraft:overworld", "Survival")));
    changes.put(
        "markers.layer-icons", List.of(Map.of("layer", "spawn"), Map.of("icon", "taerra:shop")));
    changes.put("markers.spawn.enabled", false);
    changes.put("storage.database.password", "00123");
    changes.put("rendering.update-interval", null);
    assertSameSaved(shippedConfig(), changes);
  }

  @Test
  @DisplayName("odd values, inline and closing comments are saved as Bukkit saved them")
  void savesOddValuesLikeBukkit() throws InvalidConfigurationException {
    assertSameSaved(
        """
        # Heading

        # About a
        a: 1 # one
        b: # the list
        - 'yes'
        - "true"
        - 0x1F
        - 1.50
        - ~
        empty: {}
        nothing:
        text: |
          two
          lines
        long: "a sentence that is a good deal longer than eighty characters, so that it has to be folded"
        c:
          # Inside
          d: {e: 1, f: [1, 2]}
        # The end
        """,
        Map.of("c.g", "2026-12-24", "h.i.j", List.of()));
  }

  @Test
  @DisplayName("the stores' lists of maps are saved as Bukkit saved them")
  void savesStoresLikeBukkit() throws InvalidConfigurationException {
    final Map<String, Object> region = new LinkedHashMap<>();
    region.put("id", "00000000-0000-0000-0000-000000000001");
    region.put("name", "");
    region.put("color", "#ff8800");
    region.put("reset", 1_766_500_000_000L);
    region.put("chunks", List.of("0,0", "-1,12"));
    assertSameSaved(
        "", Map.of("regions", List.of(region, Map.of("x", 1.5)), "grants.a", List.of("b.c")));
  }
}
