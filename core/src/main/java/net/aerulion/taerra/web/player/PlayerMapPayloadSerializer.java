package net.aerulion.taerra.web.player;

import java.util.HashMap;
import java.util.Map;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffects;
import org.jetbrains.annotations.NotNull;

public final class PlayerMapPayloadSerializer {

  private PlayerMapPayloadSerializer() {
    super();
  }

  public static boolean shouldIncludePlayer(
      final @NotNull Platform platform, final @NotNull ServerPlayer player) {
    return !player.hasEffect(MobEffects.INVISIBILITY)
        && !platform.vanished(player)
        && !platform.has(player, TaerraPermission.HIDE.node());
  }

  public static @NotNull Map<String, Object> serialize(
      final @NotNull Platform platform, final @NotNull ServerPlayer player) {
    final @NotNull Map<String, Object> data = new HashMap<>();
    data.put("name", player.getGameProfile().name());
    data.put("uuid", player.getUUID().toString());
    data.put("world", WorldKeys.id(player.level()));
    data.put("x", player.getBlockX());
    data.put("y", player.getBlockY());
    data.put("z", player.getBlockZ());
    data.put("yaw", player.getYRot());
    data.put("color", String.format("#%06x", locatorBarColor(player)));
    data.put("mod", platform.hasMod(player));
    return data;
  }

  private static int locatorBarColor(final @NotNull ServerPlayer player) {
    return player
            .waypointIcon()
            .cloneAndAssignStyle(player)
            .color
            .orElseGet(() -> ARGB.setBrightness(ARGB.color(255, player.getUUID().hashCode()), 0.9F))
        & 0xFFFFFF;
  }
}
