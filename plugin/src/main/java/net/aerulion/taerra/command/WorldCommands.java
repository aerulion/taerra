package net.aerulion.taerra.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import java.util.List;
import net.aerulion.taerra.rendering.queue.WorldChanges;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class WorldCommands {

  private WorldCommands() {
    super();
  }

  @SuppressWarnings("unchecked")
  static void watch(final @NotNull Commands commands, final @NotNull WorldChanges changes) {
    final @NotNull CommandNode<CommandSourceStack> root =
        (CommandNode<CommandSourceStack>) (CommandNode<?>) commands.parseBox().dispatcher.getRoot();
    after(root.getChild("minecraft:setblock"), context -> box(context, changes, "pos", "pos"));
    after(root.getChild("minecraft:fill"), context -> box(context, changes, "from", "to"));
    after(root.getChild("minecraft:fillbiome"), context -> box(context, changes, "from", "to"));
    after(root.getChild("minecraft:clone"), context -> cloned(context, changes));
  }

  static <S> void after(final @Nullable CommandNode<S> node, final @NotNull Action<S> action) {
    if (node == null) {
      return;
    }
    for (final @NotNull CommandNode<S> child : List.copyOf(node.getChildren())) {
      after(child, action);
      final @Nullable Command<S> command = child.getCommand();
      if (command != null) {
        node.addChild(
            LiteralArgumentBuilder.<S>literal(child.getName())
                .executes(context -> {
                  final int result = command.run(context);
                  action.run(context);
                  return result;
                })
                .build());
      }
    }
  }

  private static void box(
      final @NotNull CommandContext<CommandSourceStack> context,
      final @NotNull WorldChanges changes,
      final @NotNull String from,
      final @NotNull String to) {
    changes.boxChanged(
        context.getSource().getLevel(),
        BlockPosArgument.getBlockPos(context, from),
        BlockPosArgument.getBlockPos(context, to));
  }

  private static void cloned(
      final @NotNull CommandContext<CommandSourceStack> context,
      final @NotNull WorldChanges changes)
      throws CommandSyntaxException {
    final @NotNull BlockPos begin = BlockPosArgument.getBlockPos(context, "begin");
    final @NotNull BlockPos end = BlockPosArgument.getBlockPos(context, "end");
    final @NotNull BlockPos destination = BlockPosArgument.getBlockPos(context, "destination");
    changes.boxChanged(
        level(context, "targetDimension"),
        destination,
        destination.offset(BoundingBox.fromCorners(begin, end).getLength()));
    if (has(context, "move")) {
      changes.boxChanged(level(context, "sourceDimension"), begin, end);
    }
  }

  private static @NotNull ServerLevel level(
      final @NotNull CommandContext<CommandSourceStack> context, final @NotNull String argument)
      throws CommandSyntaxException {
    return has(context, argument)
        ? DimensionArgument.getDimension(context, argument)
        : context.getSource().getLevel();
  }

  private static boolean has(
      final @NotNull CommandContext<CommandSourceStack> context, final @NotNull String node) {
    return context.getNodes().stream().anyMatch(parsed -> parsed.getNode().getName().equals(node));
  }

  @FunctionalInterface
  interface Action<S> {

    void run(@NotNull CommandContext<S> context) throws CommandSyntaxException;
  }
}
