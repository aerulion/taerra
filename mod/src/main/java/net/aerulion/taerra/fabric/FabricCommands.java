package net.aerulion.taerra.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.Collection;
import net.aerulion.taerra.command.Nodes;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class FabricCommands {

  private FabricCommands() {
    super();
  }

  static void add(
      final @NotNull MinecraftServer server,
      final @NotNull Collection<? extends CommandNode<CommandSourceStack>> nodes) {
    final @NotNull Commands ours = new Commands(dispatcher -> register(server, dispatcher, nodes));
    final @NotNull Commands commands = server.getCommands();
    ours.parseBox()
        .dispatcher
        .getRoot()
        .getChildren()
        .forEach(commands.parseBox().dispatcher.getRoot()::addChild);
    ours.suggestionBox()
        .dispatcher
        .getRoot()
        .getChildren()
        .forEach(commands.suggestionBox().dispatcher.getRoot()::addChild);
  }

  static void register(
      final @NotNull MinecraftServer server,
      final @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
      final @NotNull Collection<? extends CommandNode<CommandSourceStack>> nodes) {
    nodes.forEach(node -> dispatcher.getRoot().addChild(convert(server, node)));
  }

  static @NotNull CommandNode<CommandSourceStack> convert(
      final @NotNull MinecraftServer server, final @NotNull CommandNode<CommandSourceStack> node) {
    final @NotNull ArgumentBuilder<CommandSourceStack, ?> builder =
        node instanceof final @NotNull ArgumentCommandNode<CommandSourceStack, ?> argument
            ? RequiredArgumentBuilder.<CommandSourceStack, Object>argument(
                    argument.getName(), type(argument.getType()))
                .suggests(suggestions(argument.getCustomSuggestions()))
            : LiteralArgumentBuilder.literal(node.getName());
    builder.executes(node.getCommand());
    if (node.getRequirement() instanceof final @NotNull Nodes.Requirement requirement) {
      builder.requires(
          PermissionPredicates.custom(
              context ->
                  requirement.permissions().stream()
                      .anyMatch(
                          permission -> FabricPermissions.has(server, context, permission.node())),
              false));
    }
    node.getChildren().forEach(child -> builder.then(convert(server, child)));
    return builder.build();
  }

  @SuppressWarnings("unchecked")
  private static @NotNull ArgumentType<Object> type(final @NotNull ArgumentType<?> type) {
    return (ArgumentType<Object>)
        switch (type) {
          case final @NotNull IntegerArgumentType number ->
              IntegerArgument.integer(number.getMinimum(), number.getMaximum());
          case final @NotNull StringArgumentType text ->
              switch (text.getType()) {
                case SINGLE_WORD -> StringArgument.word();
                case QUOTABLE_PHRASE -> StringArgument.string();
                case GREEDY_PHRASE -> StringArgument.greedyString();
              };
          case final @NotNull BoolArgumentType _ -> BooleanArgument.bool();
          default -> type;
        };
  }

  @SuppressWarnings("unchecked")
  private static @Nullable SuggestionProvider<CommandSourceStack> suggestions(
      final @Nullable SuggestionProvider<CommandSourceStack> provider) {
    if (provider == null) {
      return null;
    }
    final @NotNull ServerOnlyCustomSuggestion suggestion =
        (_, context, builder) ->
            provider.getSuggestions(
                (CommandContext<CommandSourceStack>) (CommandContext<?>) context, builder);
    return suggestion.toBrigadier();
  }
}
