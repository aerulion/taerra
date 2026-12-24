package net.aerulion.taerra.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlFileTest {

  @TempDir Path folder;

  @Test
  @DisplayName("a missing file is written from the shipped one, and its lists count as defaults")
  void shippedDefaults() throws IOException {
    final Path file = this.folder.resolve("config.yml");
    final String shipped = "# Port\nweb:\n  port: 8100\nlayers: [ a, b ]\n";
    YamlFile.load(file.toFile(), shipped);
    assertEquals(shipped, Files.readString(file));

    Files.writeString(file, "web:\n  host: here\n");
    final YamlFile partial = YamlFile.load(file.toFile(), shipped);

    assertEquals(List.of("a", "b"), partial.getStringList("layers"));
    assertEquals(8100, partial.get("web.port"));
    assertEquals(1, partial.getInt("web.port", 1));
    assertFalse(partial.isSet("web.port"));
    assertEquals("web:\n  host: here\n", partial.saveToString());
  }

  @Test
  @DisplayName("a file that can't be read is kept beside it before a save overwrites it")
  void keepsBroken() throws IOException {
    final Path file = this.folder.resolve("regions.yml");
    Files.writeString(file, "regions: [ {");

    YamlFile.load(file.toFile()).save(file.toFile());

    assertEquals("regions: [ {", Files.readString(this.folder.resolve("regions.yml.broken")));
  }

  @Test
  @DisplayName("setting nothing removes a key, and a map reads back as a section")
  void setsAndRemoves() {
    final YamlFile file = new YamlFile();
    file.set("a.b", 1);
    file.set("names", Map.of("minecraft:overworld", "Survival"));
    assertEquals(1, file.getInt("a.b", 0));
    assertEquals(Set.of("minecraft:overworld"), file.getSection("names").getKeys());

    file.set("a.b", null);
    file.set("c.d", null);

    assertNull(file.get("a.b"));
    assertFalse(file.contains("c"));
    assertTrue(file.contains("names"));
  }

  @Test
  @DisplayName("a key with a dot in it stays one key")
  void dottedKeys() {
    final YamlFile file = YamlFile.parse("names:\n  'pack:maps/v1.2': Old\n");

    assertEquals(Set.of("pack:maps/v1.2"), file.getSection("names").getKeys());
    assertEquals("Old", file.getSection("names").getString("pack:maps/v1.2"));
    assertEquals("names:\n  pack:maps/v1.2: Old\n", file.saveToString());
  }
}
