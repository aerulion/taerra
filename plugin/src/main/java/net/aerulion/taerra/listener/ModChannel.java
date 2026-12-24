package net.aerulion.taerra.listener;

import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

public record ModChannel(@NotNull Platform platform, @NotNull ModHandshake handshake)
    implements Listener, PluginMessageListener {

  public void start(final @NotNull Plugin plugin) {
    final @NotNull Messenger messenger = plugin.getServer().getMessenger();
    messenger.registerOutgoingPluginChannel(plugin, ModHandshake.CHANNEL);
    messenger.registerIncomingPluginChannel(plugin, ModHandshake.CHANNEL, this);
    plugin.getServer().getPluginManager().registerEvents(this, plugin);
  }

  @EventHandler
  public void onRegister(final @NotNull PlayerRegisterChannelEvent event) {
    if (ModHandshake.CHANNEL.equals(event.getChannel())) {
      this.handshake.greet(PaperWorlds.player(event.getPlayer()));
    }
  }

  @EventHandler
  public void onJoin(final @NotNull PlayerJoinEvent event) {
    final @NotNull ServerPlayer player = PaperWorlds.player(event.getPlayer());
    if (this.platform.hasMod(player)) {
      this.handshake.greet(player);
    }
  }

  @EventHandler
  public void onQuit(final @NotNull PlayerQuitEvent event) {
    this.handshake.left(event.getPlayer().getUniqueId());
  }

  @Override
  public void onPluginMessageReceived(
      final @NotNull String channel, final @NotNull Player player, final byte @NotNull [] message) {
    if (ModHandshake.CHANNEL.equals(channel)) {
      this.handshake.answered(player.getUniqueId(), message);
    }
  }
}
