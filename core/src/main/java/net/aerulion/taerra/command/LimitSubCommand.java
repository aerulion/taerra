package net.aerulion.taerra.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.chat.RenderFeedback;
import net.aerulion.taerra.config.ConfigEditor;
import net.aerulion.taerra.limit.WorldLimits;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.model.WorldLimit;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LimitSubCommand extends TaerraSubCommand {

  private final @NotNull ConfigEditor editor;
  private final @NotNull RenderFeedback feedback;
  private final @NotNull WorldLimits limits;

  public LimitSubCommand(
      final @NotNull Platform platform,
      final @NotNull ConfigEditor editor,
      final @NotNull RenderFeedback feedback,
      final @NotNull WorldLimits limits) {
    super(platform);
    this.editor = editor;
    this.feedback = feedback;
    this.limits = limits;
  }

  private static @NotNull ColumnPos column(
      final @NotNull CommandContext<CommandSourceStack> context, final @NotNull String name)
      throws CommandSyntaxException {
    return ColumnPosArgument.getColumnPos(context, name);
  }

  private static @NotNull ServerLevel world(
      final @NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
    return DimensionArgument.getDimension(context, "world");
  }

  private static @NotNull Component describe(final @NotNull WorldLimit limit) {
    return switch (limit.shape()) {
      case CIRCLE, SQUARE ->
          Messages.tr(
              "limit." + limit.shape().name().toLowerCase(Locale.ROOT),
              Messages.value(limit.radius()),
              Messages.value(limit.centerX() + ", " + limit.centerZ()));
      case RECTANGLE ->
          Messages.tr(
              "limit.rectangle",
              Messages.value(limit.minX() + ", " + limit.minZ()),
              Messages.value(limit.maxX() + ", " + limit.maxZ()));
    };
  }

  @Override
  @KeyPattern.Value
  public @NotNull String name() {
    return "limit";
  }

  @Override
  public @NotNull List<TaerraPermission> permissions() {
    return List.of(TaerraPermission.LIMIT);
  }

  @Override
  public @NotNull LiteralArgumentBuilder<CommandSourceStack> command() {
    return builder()
        .then(
            Commands.argument("world", DimensionArgument.dimension())
                .executes(this::show)
                .then(
                    Commands.literal("circle")
                        .then(
                            Commands.argument("center", ColumnPosArgument.columnPos())
                                .then(
                                    Commands.argument("radius", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                          final @NotNull ColumnPos center =
                                              column(context, "center");
                                          return apply(
                                              context,
                                              WorldLimit.circle(
                                                  center.x(),
                                                  center.z(),
                                                  IntegerArgumentType.getInteger(
                                                      context, "radius")));
                                        }))))
                .then(
                    Commands.literal("square")
                        .then(
                            Commands.argument("center", ColumnPosArgument.columnPos())
                                .then(
                                    Commands.argument("radius", IntegerArgumentType.integer(1))
                                        .executes(context -> {
                                          final @NotNull ColumnPos center =
                                              column(context, "center");
                                          return apply(
                                              context,
                                              WorldLimit.square(
                                                  center.x(),
                                                  center.z(),
                                                  IntegerArgumentType.getInteger(
                                                      context, "radius")));
                                        }))))
                .then(
                    Commands.literal("rectangle")
                        .then(
                            Commands.argument("from", ColumnPosArgument.columnPos())
                                .then(
                                    Commands.argument("to", ColumnPosArgument.columnPos())
                                        .executes(context -> {
                                          final @NotNull ColumnPos from = column(context, "from");
                                          final @NotNull ColumnPos to = column(context, "to");
                                          return apply(
                                              context,
                                              WorldLimit.rectangle(
                                                  from.x(), from.z(), to.x(), to.z()));
                                        }))))
                .then(Commands.literal("remove").executes(context -> apply(context, null))));
  }

  private int show(final @NotNull CommandContext<CommandSourceStack> context)
      throws CommandSyntaxException {
    final @NotNull String worldName = WorldKeys.id(world(context));
    final @Nullable WorldLimit limit = this.limits.get(worldName);
    feedback(
        context,
        limit == null
            ? Messages.info("limit.none", Messages.world(worldName))
            : Messages.info("limit.current", Messages.world(worldName), describe(limit)));
    return SUCCESS;
  }

  private int apply(
      final @NotNull CommandContext<CommandSourceStack> context, final @Nullable WorldLimit limit)
      throws CommandSyntaxException {
    final @NotNull ServerLevel world = world(context);
    this.feedback.report(
        sender(context).audience(),
        WorldKeys.id(world),
        limit == null
            ? Messages.tr("render.what.unlimited")
            : Messages.tr("render.what.limited", describe(limit)),
        this.editor.setLimit(world, limit, sender(context).name()));
    return SUCCESS;
  }
}
