package net.aerulion.taerra.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.aerulion.taerra.chat.Formats;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.chat.RenderFeedback;
import net.aerulion.taerra.model.TileGeometry;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.rendering.RenderService;
import net.aerulion.taerra.storage.MapImageExports;
import net.aerulion.taerra.storage.WorldImageExport;
import net.aerulion.taerra.util.Throwables;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class RenderSubCommand extends TaerraSubCommand {

  private final @NotNull RenderService renders;
  private final @NotNull RenderFeedback feedback;
  private final @NotNull MapImageExports exports;

  public RenderSubCommand(
      final @NotNull Platform platform,
      final @NotNull RenderService renders,
      final @NotNull RenderFeedback feedback,
      final @NotNull MapImageExports exports) {
    super(platform);
    this.renders = renders;
    this.feedback = feedback;
    this.exports = exports;
  }

  private static @NotNull BlockPos defaultCenter(
      final @NotNull CommandContext<CommandSourceStack> context, final @NotNull ServerLevel world) {
    if (context.getSource().getEntity() instanceof final @NotNull ServerPlayer player
        && player.level() == world) {
      return player.blockPosition();
    }
    return world.getLevelData().getRespawnData().pos();
  }

  private static @NotNull ServerLevel world(
      final @NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    return DimensionArgument.getDimension(context, "world");
  }

  private static @NotNull Component exported(
      final @NotNull String layer, final @Nullable WorldImageExport export, final long millis) {
    return export == null
        ? Messages.warning("image.empty", Messages.value(layer))
        : Messages.success(
            "image.done",
            Messages.value(layer)
                .hoverEvent(
                    Messages.parts(
                            Messages.value(export.width() + " × " + export.height() + " px"),
                            Messages.tr("unit.tiles", Messages.value(export.tiles())),
                            Messages.value(Formats.megabytes(export.bytes())),
                            Messages.value(Formats.duration(millis)))
                        .color(Messages.TEXT)),
            Messages.copyable("exports/" + export.file().getFileName()));
  }

  @Override
  @KeyPattern.Value
  public @NotNull String name() {
    return "render";
  }

  @Override
  public @NotNull List<TaerraPermission> permissions() {
    return List.of(
        TaerraPermission.RENDER_WORLD,
        TaerraPermission.RENDER_AREA,
        TaerraPermission.RENDER_CANCEL,
        TaerraPermission.RENDER_FLUSH,
        TaerraPermission.RENDER_IMAGE);
  }

  @Override
  public boolean register() {
    return true;
  }

  @Override
  public @NotNull LiteralArgumentBuilder<CommandSourceStack> command() {
    return builder()
        .then(
            Commands.literal("cancel")
                .requires(requires(TaerraPermission.RENDER_CANCEL))
                .executes(this::cancel))
        .then(
            Commands.literal("flush")
                .requires(requires(TaerraPermission.RENDER_FLUSH))
                .executes(this::flush))
        .then(
            Commands.literal("full")
                .requires(requires(TaerraPermission.RENDER_WORLD))
                .then(
                    Commands.argument("world", DimensionArgument.dimension()).executes(this::full)))
        .then(
            Commands.literal("radius")
                .requires(requires(TaerraPermission.RENDER_AREA))
                .then(
                    Commands.argument("world", DimensionArgument.dimension())
                        .then(
                            Commands.argument("radius", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                  final @NotNull BlockPos center =
                                      defaultCenter(context, world(context));
                                  return radius(context, center.getX(), center.getZ());
                                }))
                        .then(
                            Commands.argument("center_x", IntegerArgumentType.integer())
                                .then(
                                    Commands.argument("center_z", IntegerArgumentType.integer())
                                        .then(
                                            Commands.argument(
                                                    "radius", IntegerArgumentType.integer(1))
                                                .executes(context ->
                                                    radius(
                                                        context,
                                                        IntegerArgumentType.getInteger(
                                                            context, "center_x"),
                                                        IntegerArgumentType.getInteger(
                                                            context, "center_z"))))))))
        .then(
            Commands.literal("image")
                .requires(requires(TaerraPermission.RENDER_IMAGE))
                .then(
                    Commands.argument("world", DimensionArgument.dimension())
                        .executes(context -> image(context, 0))
                        .then(
                            Commands.argument(
                                    "zoom", IntegerArgumentType.integer(0, TileGeometry.MAX_ZOOM))
                                .executes(context ->
                                    image(
                                        context,
                                        IntegerArgumentType.getInteger(context, "zoom"))))));
  }

  private int full(final @NotNull CommandContext<CommandSourceStack> context)
      throws CommandSyntaxException {
    final @NotNull ServerLevel world = world(context);
    this.feedback.report(
        sender(context).audience(),
        WorldKeys.id(world),
        RenderFeedback.full(),
        this.renders.full(world));
    return SUCCESS;
  }

  private int radius(
      final @NotNull CommandContext<CommandSourceStack> context,
      final int centerX,
      final int centerZ)
      throws CommandSyntaxException {
    final @NotNull ServerLevel world = world(context);
    final int radius = IntegerArgumentType.getInteger(context, "radius");
    this.feedback.report(
        sender(context).audience(),
        WorldKeys.id(world),
        Messages.tr(
            "render.what.radius", Messages.value(radius), Messages.value(centerX + ", " + centerZ)),
        this.renders.radius(world, centerX, centerZ, radius));
    return SUCCESS;
  }

  private int cancel(final @NotNull CommandContext<CommandSourceStack> context) {
    final Platform.@NotNull Sender sender = sender(context);
    this.feedback.later(
        sender.audience(),
        () -> RenderFeedback.canceled(this.renders.cancel("Canceled by " + sender.name())));
    return SUCCESS;
  }

  private int flush(final @NotNull CommandContext<CommandSourceStack> context) {
    final Platform.@NotNull Sender sender = sender(context);
    this.feedback.later(
        sender.audience(),
        () -> RenderFeedback.flushed(this.renders.flush("Flushed by " + sender.name())));
    return SUCCESS;
  }

  private int image(final @NotNull CommandContext<CommandSourceStack> context, final int zoom)
      throws CommandSyntaxException {
    final @NotNull ServerLevel world = world(context);
    final Platform.@NotNull Sender sender = sender(context);
    final @Nullable CompletableFuture<Void> export =
        this.exports.start(
            world,
            zoom,
            (layer, image, millis) ->
                this.feedback.send(sender.audience(), exported(layer, image, millis)));
    if (export == null) {
      feedback(context, Messages.error("image.busy"));
      return SUCCESS;
    }
    feedback(
        context,
        Messages.info(
            "image.started",
            Messages.value(MapImageExports.LAYERS),
            Messages.world(WorldKeys.id(world)),
            Messages.value("1/" + (1 << zoom))));
    export.exceptionally(error -> {
      this.feedback.send(
          sender.audience(),
          Messages.error(
              "image.failed", Messages.value(Throwables.describe(Throwables.unwrap(error)))));
      return null;
    });
    return SUCCESS;
  }
}
