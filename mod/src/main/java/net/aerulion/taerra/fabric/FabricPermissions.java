package net.aerulion.taerra.fabric;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.aerulion.taerra.permission.TaerraPermission;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.players.NameAndId;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class FabricPermissions {

  private static final @NotNull Set<String> CHEATS =
      Set.of(TaerraPermission.TELEPORT.node(), TaerraPermission.SEE_FOG.node());

  private FabricPermissions() {
    super();
  }

  static boolean ownerHas(final @NotNull String node, final boolean cheats) {
    return TaerraPermission.holders(node) != TaerraPermission.Holders.NOBODY
        && (cheats || !CHEATS.contains(node));
  }

  static boolean operator(final @NotNull MinecraftServer server, final @NotNull UUID player) {
    return server
        .getProfilePermissions(new NameAndId(player, ""))
        .level()
        .isEqualOrHigherThan(PermissionLevel.GAMEMASTERS);
  }

  static @Nullable Identifier identifier(final @NotNull String node) {
    return Identifier.tryBuild(
        TaerraFabric.MOD_ID, node.substring(node.indexOf('.') + 1).toLowerCase(Locale.ROOT));
  }

  static boolean has(
      final @NotNull MinecraftServer server,
      final @NotNull PermissionContextOwner holder,
      final @NotNull String node) {
    final @NotNull PermissionContext context = holder.getPermissionContext();
    if (context.type() == PermissionContext.Type.PLAYER
        && server.isSingleplayer()
        && server.getSingleplayerProfile() != null
        && server.getSingleplayerProfile().id().equals(context.uuid())) {
      return ownerHas(
          node, context.permissionLevel().isEqualOrHigherThan(PermissionLevel.GAMEMASTERS));
    }
    final @Nullable Identifier id = identifier(node);
    return id != null
        && switch (TaerraPermission.holders(node)) {
          case EVERYONE -> context.checkPermission(id, true);
          case OPERATORS -> context.checkPermission(id, PermissionLevel.GAMEMASTERS);
          case NOBODY -> context.checkPermission(id, false);
        };
  }
}
