package net.aerulion.taerra.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.function.Predicate;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.ThrowingFunction;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.text.ComponentLike;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public abstract sealed class TaerraSubCommand
    permits ConfigSubCommand,
        DebugSubCommand,
        DevicesSubCommand,
        ImportSubCommand,
        LimitSubCommand,
        LoginSubCommand,
        LogoutSubCommand,
        ModSubCommand,
        RenderSubCommand,
        StatusSubCommand,
        WaypointSubCommand {

  protected static final int SUCCESS = Command.SINGLE_SUCCESS;

  protected final @NotNull Platform platform;

  protected TaerraSubCommand(final @NotNull Platform platform) {
    super();
    this.platform = platform;
  }

  @KeyPattern.Value
  public abstract @NotNull String name();

  public @NotNull List<String> aliases() {
    return List.of();
  }

  public abstract @NotNull List<TaerraPermission> permissions();

  final boolean allowed(final Platform.@NotNull Sender sender) {
    return permissions().stream().anyMatch(sender::has);
  }

  public boolean register() {
    return false;
  }

  protected final @NotNull LiteralArgumentBuilder<CommandSourceStack> builder() {
    return Commands.literal(name()).requires(source -> allowed(this.platform.sender(source)));
  }

  public abstract @NotNull LiteralArgumentBuilder<CommandSourceStack> command();

  protected final @NotNull Predicate<CommandSourceStack> requires(
      final @NotNull TaerraPermission permission) {
    return source -> this.platform.sender(source).has(permission);
  }

  protected final Platform.@NotNull Sender sender(
      final @NotNull CommandContext<CommandSourceStack> context) {
    return this.platform.sender(context.getSource());
  }

  protected final int playerScope(
      final @NotNull CommandContext<CommandSourceStack> context,
      final @NotNull ThrowingFunction<
                  ? super ServerPlayer, Integer, ? extends CommandSyntaxException>
              function)
      throws CommandSyntaxException {
    if (!(context.getSource().getEntity() instanceof final @NotNull ServerPlayer player)) {
      feedback(context, Messages.error("error.player_only"));
      return SUCCESS;
    }
    return function.apply(player);
  }

  protected final void feedback(
      final @NotNull CommandContext<CommandSourceStack> context,
      final @NotNull ComponentLike message) {
    sender(context).audience().sendMessage(message);
  }
}
