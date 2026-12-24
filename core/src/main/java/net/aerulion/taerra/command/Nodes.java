package net.aerulion.taerra.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.function.Predicate;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import org.jetbrains.annotations.NotNull;

public final class Nodes {

  private Nodes() {
    super();
  }

  static @NotNull LiteralArgumentBuilder<CommandSourceStack> literal(final @NotNull String name) {
    return LiteralArgumentBuilder.literal(name);
  }

  static <T> @NotNull RequiredArgumentBuilder<CommandSourceStack, T> argument(
      final @NotNull String name, final @NotNull ArgumentType<T> type) {
    return RequiredArgumentBuilder.argument(name, type);
  }

  public record Requirement(@NotNull Platform platform, @NotNull List<TaerraPermission> permissions)
      implements Predicate<CommandSourceStack> {

    @Override
    public boolean test(final @NotNull CommandSourceStack source) {
      final Platform.@NotNull Sender sender = this.platform.sender(source);
      return this.permissions.stream().anyMatch(sender::has);
    }
  }
}
