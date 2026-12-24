package net.aerulion.taerra.waypoint;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import net.aerulion.taerra.yaml.YamlFile;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DynmapImport {

  private final @NotNull File folder;
  private final @NotNull Function<String, @Nullable String> worlds;
  private final @NotNull Waypoints waypoints;

  public DynmapImport(
      final @NotNull File folder,
      final @NotNull Function<String, @Nullable String> worlds,
      final @NotNull Waypoints waypoints) {
    super();
    this.folder = folder;
    this.worlds = worlds;
    this.waypoints = waypoints;
  }

  public @NotNull String location(final @NotNull String path) {
    return Path.of("")
        .toAbsolutePath()
        .relativize(this.folder.toPath().toAbsolutePath().normalize().resolve(path))
        .toString();
  }

  public @Nullable Report run(final @NotNull String path) {
    final @NotNull File file = new File(this.folder, path);
    if (!file.isFile()) {
      return null;
    }
    final @NotNull DynmapMarkers.Parsed parsed = DynmapMarkers.parse(YamlFile.load(file));
    final @NotNull Set<String> taken = new HashSet<>();
    this.waypoints.names().forEach(name -> taken.add(name.toLowerCase(Locale.ROOT)));
    final @NotNull List<Waypoints.Waypoint> imported = new ArrayList<>();
    final @NotNull Set<String> groups = new HashSet<>();
    int existing = 0;
    int unknownWorlds = 0;
    for (final @NotNull DynmapMarkers.Found found : parsed.points()) {
      final @Nullable String world = this.worlds.apply(found.world());
      if (world == null) {
        unknownWorlds++;
      } else if (!taken.add(found.name().toLowerCase(Locale.ROOT))) {
        existing++;
      } else {
        imported.add(
            new Waypoints.Waypoint(
                found.name(),
                world,
                BlockPos.containing(found.x(), found.y(), found.z()),
                found.rgb(),
                found.icon(),
                found.group()));
        final @Nullable String groupId = Waypoints.groupLayerId(found.group());
        if (groupId != null) {
          groups.add(groupId);
        }
      }
    }
    parsed.hiddenGroups().forEach(this.waypoints::hideByDefault);
    this.waypoints.addAll(imported);
    return new Report(
        parsed.points().size(),
        parsed.shapes(),
        imported.size(),
        groups.size(),
        existing,
        unknownWorlds);
  }

  public record Report(
      int points, int shapes, int imported, int groups, int existing, int unknownWorlds) {

    public boolean empty() {
      return this.points == 0 && this.shapes == 0;
    }
  }
}
