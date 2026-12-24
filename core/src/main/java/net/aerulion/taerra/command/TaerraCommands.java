package net.aerulion.taerra.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aerulion.taerra.chat.Formats;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.platform.Platform;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.jetbrains.annotations.NotNull;

public final class TaerraCommands {

  private TaerraCommands() {
    super();
  }

  public static @NotNull Map<LiteralCommandNode<CommandSourceStack>, List<String>> nodes(
      final @NotNull Platform platform,
      final @NotNull List<? extends TaerraSubCommand> subCommands) {
    final @NotNull Map<LiteralCommandNode<CommandSourceStack>, List<String>> nodes =
        new LinkedHashMap<>();
    final @NotNull LiteralArgumentBuilder<CommandSourceStack> taerraCommand =
        Commands.literal("taerra");
    for (final @NotNull TaerraSubCommand subCommand : subCommands) {
      taerraCommand.then(subCommand.command());
      if (subCommand.register()) {
        nodes.put(subCommand.command().build(), subCommand.aliases());
      }
    }
    taerraCommand.executes(context -> {
      sendHelp(platform, subCommands, platform.sender(context.getSource()));
      return Command.SINGLE_SUCCESS;
    });
    nodes.put(taerraCommand.build(), List.of());
    return nodes;
  }

  private static void sendHelp(
      final @NotNull Platform platform,
      final @NotNull List<? extends TaerraSubCommand> subCommands,
      final Platform.@NotNull Sender sender) {
    final @NotNull List<Component> lines = new ArrayList<>();
    lines.add(Messages.header(Messages.value(Formats.build(platform.version()))));
    for (final @NotNull TaerraSubCommand subCommand : subCommands) {
      if (subCommand.allowed(sender)) {
        final @NotNull Component description = Messages.tr("command." + subCommand.name());
        lines.add(
            Messages.indent(
                Messages.suggest("/taerra " + subCommand.name(), description),
                description.color(Messages.MUTED)));
      }
    }
    sender.audience().sendMessage(Messages.lines(lines));
  }
}
