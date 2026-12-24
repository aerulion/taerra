package net.aerulion.taerra.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.aerulion.taerra.chat.Formats;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.kyori.adventure.key.KeyPattern;
import net.kyori.adventure.text.Component;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ModSubCommand extends TaerraSubCommand {

  private final @NotNull ModHandshake handshake;

  public ModSubCommand(final @NotNull Platform platform, final @NotNull ModHandshake handshake) {
    super(platform);
    this.handshake = handshake;
  }

  @Override
  @KeyPattern.Value
  public @NotNull String name() {
    return "mod";
  }

  @Override
  public @NotNull List<TaerraPermission> permissions() {
    return List.of(TaerraPermission.MODS);
  }

  @Override
  public @NotNull LiteralArgumentBuilder<CommandSourceStack> command() {
    return builder().executes(this::list);
  }

  private int list(final @NotNull CommandContext<CommandSourceStack> context) {
    final @NotNull List<ServerPlayer> online = this.platform.server().getPlayerList().getPlayers();
    final @NotNull List<ServerPlayer> players =
        online.stream()
            .filter(player -> this.platform.hasMod(player))
            .sorted(
                Comparator.comparing(
                    ServerPlayer::getScoreboardName, String.CASE_INSENSITIVE_ORDER))
            .toList();
    if (players.isEmpty()) {
      feedback(context, Messages.info("mod.none"));
      return SUCCESS;
    }
    final @NotNull List<Component> lines = new ArrayList<>();
    lines.add(Messages.header(Messages.tr("mod.title")));
    lines.add(
        Messages.indent(
            Messages.tr(
                "mod.count", Messages.value(players.size()), Messages.value(online.size()))));
    for (final @NotNull ServerPlayer player : players) {
      final @Nullable String version = this.handshake.version(player.getUUID());
      lines.add(
          Messages.indent(
              Messages.value(player.getScoreboardName()),
              version == null
                  ? Messages.tr("mod.unknown").color(Messages.MUTED)
                  : Component.text(Formats.build(version), Messages.MUTED)));
    }
    feedback(context, Messages.lines(lines));
    return SUCCESS;
  }
}
