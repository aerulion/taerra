package net.aerulion.taerra.waypoint;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.player.Preferences;
import net.aerulion.taerra.util.MainThread;
import net.aerulion.taerra.util.Names;
import net.aerulion.taerra.world.Bounds;
import net.aerulion.taerra.world.WorldPositions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WaypointEditor {

  private final @NotNull Platform platform;
  private final @NotNull TaerraConfig config;
  private final @NotNull Waypoints waypoints;
  private final @NotNull PersonalWaypoints personal;
  private final @NotNull Preferences preferences;

  public WaypointEditor(
      final @NotNull Platform platform,
      final @NotNull TaerraConfig config,
      final @NotNull Waypoints waypoints,
      final @NotNull PersonalWaypoints personal,
      final @NotNull Preferences preferences) {
    super();
    this.platform = platform;
    this.config = config;
    this.waypoints = waypoints;
    this.personal = personal;
    this.preferences = preferences;
  }

  private @Nullable CompletableFuture<? extends MapMarker.Shape> shape(
      final @NotNull ServerLevel world, final @NotNull Draft draft) {
    final @NotNull Bounds bounds = Bounds.of(world);
    final @Nullable List<List<Double>> points = draft.points();
    if (draft.kind() == Kind.POINT || points == null) {
      return bounds.inside(draft.x(), draft.z())
          ? WorldPositions.standingY(this.platform, world, draft.x(), draft.y(), draft.z())
              .thenApply(y ->
                  new MapMarker.Point(new Vec3(draft.x() + .5, y, draft.z() + .5), draft.icon()))
          : null;
    }
    if (points.stream().anyMatch(point -> !bounds.near(point.getFirst(), point.get(2)))) {
      return null;
    }
    if (draft.kind() == Kind.AREA) {
      final @NotNull List<Vec3> outline =
          Waypoints.outline(
              points.stream().map(point -> new Vec3(point.getFirst(), 0, point.get(2))).toList());
      return outline.size() < 3
          ? null
          : CompletableFuture.completedFuture(
              new MapMarker.Area(outline, bounds.minY(), bounds.maxY()));
    }
    final @NotNull List<CompletableFuture<Vec3>> placed =
        points.stream()
            .map(point ->
                WorldPositions.standingY(
                        this.platform,
                        world,
                        (int) Math.floor(point.getFirst()),
                        point.get(1) == null ? null : (int) Math.floor(point.get(1)),
                        (int) Math.floor(point.get(2)))
                    .thenApply(y -> new Vec3(point.getFirst(), y, point.get(2))))
            .toList();
    return CompletableFuture.allOf(placed.toArray(CompletableFuture[]::new))
        .thenApply(_ ->
            new MapMarker.Line(
                placed.stream().map(CompletableFuture::join).toList(), draft.smooth()));
  }

  public @NotNull CompletableFuture<Result> save(
      final @NotNull Draft draft, final @NotNull Author author) {
    final @Nullable String groupId = Waypoints.groupLayerId(draft.group());
    if (!author
        .layers()
        .test(
            draft.personal()
                ? PersonalWaypoints.LAYER
                : groupId == null ? Waypoints.LAYER : groupId)) {
      return CompletableFuture.completedFuture(Result.FORBIDDEN);
    }
    return MainThread.compose(
            this.platform,
            () -> {
              final @Nullable ServerLevel world =
                  WorldKeys.resolve(this.platform.server(), draft.world());
              final @Nullable CompletableFuture<? extends MapMarker.Shape> shaped =
                  world == null ? null : shape(world, draft);
              if (shaped == null) {
                return CompletableFuture.completedFuture(Result.INVALID);
              }
              return shaped.thenApply(shape -> {
                final @NotNull Result stored =
                    store(
                        new MapMarker(
                            draft.personal()
                                ? PersonalWaypoints.markerId(draft.name())
                                : Waypoints.markerId(draft.name()),
                            WorldKeys.id(world),
                            shape,
                            draft.name(),
                            Map.of(),
                            Names.description(draft.description()),
                            draft.rgb()),
                        draft,
                        groupId,
                        author);
                if (stored == Result.SAVED && author.uuid() != null) {
                  this.preferences.rememberWaypointColor(author.uuid(), draft.rgb());
                }
                return stored;
              });
            })
        .exceptionally(_ -> Result.FAILED);
  }

  public @NotNull CompletableFuture<Boolean> delete(
      final @NotNull String name, final boolean personal, final @NotNull Author author) {
    return MainThread.supply(
        this.platform,
        () ->
            personal
                ? this.personal.remove(author.uuid(), name)
                : mayEdit(author, name) && this.waypoints.remove(name));
  }

  @NotNull
  Result store(
      final @NotNull MapMarker marker,
      final @NotNull Draft draft,
      final @Nullable String groupId,
      final @NotNull Author author) {
    final boolean crossing =
        draft.previous() != null && draft.previousPersonal() != draft.personal();
    if (draft.personal()) {
      if (crossing && !mayEdit(author, draft.previous())) {
        return Result.FORBIDDEN;
      }
      final PersonalWaypoints.@NotNull Result saved =
          this.personal.save(author.uuid(), marker, crossing ? null : draft.previous());
      if (saved == PersonalWaypoints.Result.SAVED && crossing) {
        this.waypoints.remove(draft.previous());
      }
      return switch (saved) {
        case SAVED -> Result.SAVED;
        case TAKEN -> Result.TAKEN;
        case FULL -> Result.FULL;
        case FAILED -> Result.FAILED;
      };
    }
    if (!mayEdit(author, crossing ? null : draft.previous())) {
      return Result.FORBIDDEN;
    }
    final boolean renamed =
        crossing || draft.previous() == null || !draft.previous().equalsIgnoreCase(draft.name());
    if (renamed && this.waypoints.names().stream().anyMatch(draft.name()::equalsIgnoreCase)) {
      return Result.TAKEN;
    }
    if (groupId != null
        && draft.privateGroup()
        && author.privateGroups()
        && this.waypoints.groups().stream().noneMatch(known -> known.id().equals(groupId))) {
      this.config.setLayerPrivate(groupId, true);
    }
    this.waypoints.add(marker, draft.group());
    if (crossing) {
      this.personal.remove(author.uuid(), draft.previous());
    } else if (renamed && draft.previous() != null) {
      this.waypoints.remove(draft.previous());
    }
    return Result.SAVED;
  }

  private boolean mayEdit(final @NotNull Author author, final @Nullable String name) {
    final @Nullable String layer = name == null ? null : this.waypoints.layerOf(name);
    return layer == null || author.layers().test(layer);
  }

  public enum Kind {
    POINT,
    LINE,
    AREA
  }

  public enum Result {
    SAVED,
    INVALID,
    FORBIDDEN,
    TAKEN,
    FULL,
    FAILED
  }

  public record Author(
      @Nullable UUID uuid, @NotNull Predicate<String> layers, boolean privateGroups) {}

  public record Draft(
      @NotNull String name,
      int rgb,
      @Nullable String group,
      boolean privateGroup,
      @NotNull String world,
      @NotNull Kind kind,
      int x,
      @Nullable Integer y,
      int z,
      @Nullable List<List<Double>> points,
      boolean smooth,
      @Nullable String description,
      @Nullable String previous,
      boolean previousPersonal,
      boolean personal,
      @Nullable String icon) {}
}
