package net.aerulion.taerra.fabric;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.rendering.RenderService;
import net.aerulion.taerra.rendering.source.RegionDirectoryResolver;
import net.aerulion.taerra.yaml.YamlFile;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class FirstRenders {

  private static final @NotNull String WORLDS = "worlds";
  private static final long INTERVAL_TICKS = 20L;

  private final @NotNull Platform platform;
  private final @NotNull RenderService renders;
  private final @NotNull File file;
  private final @NotNull List<String> waiting;
  private @Nullable Platform.Task task;

  private FirstRenders(
      final @NotNull Platform platform,
      final @NotNull RenderService renders,
      final @NotNull List<String> waiting) {
    super();
    this.platform = platform;
    this.renders = renders;
    this.file = file(platform);
    this.waiting = waiting;
  }

  private static @NotNull File file(final @NotNull Platform platform) {
    return new File(platform.dataFolder(), "cache/first-renders.yml");
  }

  static void plan(final @NotNull Platform platform, final @NotNull List<String> worlds)
      throws IOException {
    save(file(platform), worlds);
  }

  private static void save(final @NotNull File file, final @NotNull List<String> worlds)
      throws IOException {
    if (worlds.isEmpty()) {
      Files.deleteIfExists(file.toPath());
      return;
    }
    final @NotNull YamlFile yaml = new YamlFile();
    yaml.set(WORLDS, List.copyOf(worlds));
    yaml.save(file);
  }

  static void start(final @NotNull Platform platform, final @NotNull RenderService renders) {
    final @NotNull List<String> worlds =
        new CopyOnWriteArrayList<>(YamlFile.load(file(platform)).getStringList(WORLDS));
    if (!worlds.isEmpty()) {
      final @NotNull FirstRenders first = new FirstRenders(platform, renders, worlds);
      first.task = platform.repeat(first::next, INTERVAL_TICKS, INTERVAL_TICKS);
    }
  }

  private void next() {
    if (this.waiting.isEmpty()) {
      if (this.task != null) {
        this.task.cancel();
      }
      return;
    }
    if (this.renders.rendering() != null) {
      return;
    }
    final @NotNull String world = this.waiting.getFirst();
    final @Nullable ServerLevel level = WorldKeys.resolve(this.platform.server(), world);
    if (level != null
        && RegionDirectoryResolver.resolveExistingRegionDirectory(level) != null
        && this.renders.full(level) instanceof final @NotNull RenderService.Started started) {
      started.scan().whenComplete((_, _) -> this.platform.runSync(() -> done(world)));
    } else {
      done(world);
    }
  }

  private void done(final @NotNull String world) {
    this.waiting.remove(world);
    try {
      save(this.file, this.waiting);
    } catch (final IOException e) {
      this.platform.logger().log(Level.WARNING, "Failed to save " + this.file, e);
    }
  }
}
