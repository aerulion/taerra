package net.aerulion.taerra.listener;

import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.permission.PaperPermissions;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.waypoint.PersonalWaypoints;
import net.minecraft.core.BlockPos;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.jetbrains.annotations.NotNull;

public record DeathListener(@NotNull PersonalWaypoints waypoints) implements Listener {

  private static final @NotNull String DEATH = "taerra.waypoint.death";

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onDeath(final @NotNull PlayerDeathEvent event) {
    final @NotNull Player player = event.getPlayer();
    if (!PaperPermissions.has(TaerraPermission.WAYPOINT_PERSONAL, player)
        || !PaperPermissions.has(TaerraPermission.WAYPOINT_DEATH, player)) {
      return;
    }
    final @NotNull Location at = player.getLocation();
    this.waypoints.died(
        player.getUniqueId(),
        PaperWorlds.level(at.getWorld()),
        new BlockPos(at.getBlockX(), at.getBlockY(), at.getBlockZ()),
        Messages.plain(DEATH, player.locale()),
        Messages.plainInEveryLocale(DEATH));
  }
}
