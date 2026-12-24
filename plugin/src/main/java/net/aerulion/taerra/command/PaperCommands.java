package net.aerulion.taerra.command;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.Map;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class PaperCommands {

  private PaperCommands() {
    super();
  }

  @SuppressWarnings("unchecked")
  public static void register(
      final @NotNull Plugin plugin,
      final @NotNull Map<
                  LiteralCommandNode<net.minecraft.commands.CommandSourceStack>, List<String>>
              nodes) {
    plugin
        .getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS,
            event ->
                nodes.forEach((node, aliases) ->
                    event
                        .registrar()
                        .register(
                            (LiteralCommandNode<CommandSourceStack>) (LiteralCommandNode<?>) node,
                            aliases)));
  }
}
