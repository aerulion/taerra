package net.aerulion.taerra.fabric;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.aerulion.taerra.yaml.YamlFile;
import org.jetbrains.annotations.NotNull;

record OwnSettings(@NotNull Path file, @NotNull String world) {

  static final @NotNull String LOOPBACK = "127.0.0.1";
  private static final @NotNull Map<String, String> LOCAL =
      Map.of(
          "web.host", LOOPBACK,
          "web.public-url", "",
          "storage.type", "files",
          "storage.database.host", "localhost");

  @NotNull
  List<String> resetForeign(final @NotNull YamlFile config) {
    final @NotNull Properties own = load();
    final @NotNull List<String> reset = new ArrayList<>();
    LOCAL.forEach((setting, local) -> {
      final @NotNull String value = config.getString(setting, local);
      if (!value.equals(local) && !value.equals(own.getProperty(key(setting)))) {
        config.set(setting, local);
        reset.add(setting);
      }
    });
    return reset;
  }

  void remember(final @NotNull YamlFile config) throws IOException {
    final @NotNull Properties own = load();
    final @NotNull Properties before = (Properties) own.clone();
    LOCAL.forEach((setting, local) -> {
      final @NotNull String value = config.getString(setting, local);
      if (value.equals(local)) {
        own.remove(key(setting));
      } else {
        own.setProperty(key(setting), value);
      }
    });
    if (own.equals(before)) {
      return;
    }
    Files.createDirectories(this.file.getParent());
    try (final @NotNull Writer writer = Files.newBufferedWriter(this.file)) {
      own.store(writer, null);
    }
  }

  private @NotNull String key(final @NotNull String setting) {
    return this.world + "/" + setting;
  }

  private @NotNull Properties load() {
    final @NotNull Properties own = new Properties();
    if (Files.exists(this.file)) {
      try (final @NotNull Reader reader = Files.newBufferedReader(this.file)) {
        own.load(reader);
      } catch (final IOException | IllegalArgumentException e) {
        return new Properties();
      }
    }
    return own;
  }
}
