package net.aerulion.taerra.chat;

import java.util.concurrent.TimeUnit;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public record MapHint(@NotNull TaerraConfig config, @NotNull WebSettings web) {

  public static final long DELAY_TICKS = 100L;

  static boolean due(final long lastShown, final long now, final int intervalDays) {
    return intervalDays > 0 && now - lastShown >= TimeUnit.DAYS.toMillis(intervalDays);
  }

  public boolean show(final @NotNull ServerPlayer player, final long lastShown) {
    final @NotNull Platform platform = this.config.platform();
    if (this.config.enabledWorlds().isEmpty()
        || platform.hasMod(player)
        || !due(
            lastShown,
            System.currentTimeMillis(),
            platform.config().getInt("join-hint.interval-days", 7))) {
      return false;
    }
    platform.audience(player.getUUID()).sendMessage(Messages.joinHint(this.web.publicUrl()));
    return true;
  }
}
