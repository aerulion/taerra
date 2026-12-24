package net.aerulion.taerra.permission;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperPermissions {

  private static final @NotNull Map<TaerraPermission, Permission> PERMISSIONS =
      Arrays.stream(TaerraPermission.values())
          .collect(
              Collectors.toMap(
                  Function.identity(),
                  PaperPermissions::permission,
                  (first, _) -> first,
                  () -> new EnumMap<>(TaerraPermission.class)));

  private PaperPermissions() {
    super();
  }

  private static @NotNull Permission permission(final @NotNull TaerraPermission permission) {
    return new Permission(
        permission.node(),
        permission.description(),
        switch (permission.grantedTo()) {
          case EVERYONE -> PermissionDefault.TRUE;
          case OPERATORS -> PermissionDefault.OP;
          case NOBODY -> PermissionDefault.FALSE;
        });
  }

  public static void register(final @NotNull Plugin plugin) {
    final @NotNull PluginManager manager = plugin.getServer().getPluginManager();
    PERMISSIONS.values().stream()
        .filter(permission -> manager.getPermission(permission.getName()) == null)
        .forEach(manager::addPermission);
  }

  @Contract("_, null -> false")
  public static boolean has(
      final @NotNull TaerraPermission permission, final @Nullable Permissible permissible) {
    return permissible != null && permissible.hasPermission(PERMISSIONS.get(permission));
  }
}
