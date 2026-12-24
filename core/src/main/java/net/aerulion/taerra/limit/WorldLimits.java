package net.aerulion.taerra.limit;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import net.aerulion.taerra.model.WorldLimit;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.AtomicFiles;
import net.aerulion.taerra.yaml.YamlFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldLimits {

  private final @NotNull Platform platform;
  private final @NotNull File file;
  private final @NotNull Map<String, WorldLimit> limits = new ConcurrentHashMap<>();

  public WorldLimits(final @NotNull Platform platform) {
    super();
    this.platform = platform;
    this.file = new File(platform.dataFolder(), "limits.yml");
    final @NotNull YamlFile yaml = YamlFile.load(this.file);
    for (final @NotNull Map<?, ?> entry : yaml.getMapList("limits")) {
      try {
        this.limits.put(
            (String) entry.get("world"),
            new WorldLimit(
                WorldLimit.Shape.valueOf(
                    String.valueOf(entry.get("shape")).toUpperCase(Locale.ROOT)),
                ((Number) entry.get("min-x")).intValue(),
                ((Number) entry.get("min-z")).intValue(),
                ((Number) entry.get("max-x")).intValue(),
                ((Number) entry.get("max-z")).intValue()));
      } catch (final RuntimeException e) {
        platform.logger().warning("Skipping a malformed limit in limits.yml: " + entry);
      }
    }
  }

  public @Nullable WorldLimit get(final @NotNull String worldName) {
    return this.limits.get(worldName);
  }

  public synchronized void set(final @NotNull String worldName, final @Nullable WorldLimit limit) {
    if (limit == null) {
      this.limits.remove(worldName);
    } else {
      this.limits.put(worldName, limit);
    }
    save();
  }

  private void save() {
    final @NotNull List<Map<String, Object>> entries = new ArrayList<>();
    this.limits.forEach((world, saved) ->
        entries.add(
            Map.of(
                "world", world,
                "shape", saved.shape().name().toLowerCase(Locale.ROOT),
                "min-x", saved.minX(),
                "min-z", saved.minZ(),
                "max-x", saved.maxX(),
                "max-z", saved.maxZ())));
    final @NotNull YamlFile yaml = new YamlFile();
    yaml.set("limits", entries);
    try {
      AtomicFiles.write(this.file, yaml.saveToString().getBytes(StandardCharsets.UTF_8));
    } catch (final IOException e) {
      this.platform.logger().log(Level.SEVERE, "Failed to save limits.yml", e);
    }
  }
}
