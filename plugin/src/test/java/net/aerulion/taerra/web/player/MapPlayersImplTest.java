package net.aerulion.taerra.web.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.UUID;
import net.aerulion.taerra.marker.TestPlugins;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MapPlayersImplTest {

  private static @NotNull Player player(final @NotNull UUID uuid) {
    return (Player)
        Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[] {Player.class},
            (proxy, method, args) ->
                switch (method.getName()) {
                  case "getUniqueId" -> uuid;
                  default -> throw new UnsupportedOperationException(method.getName());
                });
  }

  @Test
  @DisplayName("a player stays hidden while any plugin hides them, until it shows them or stops")
  void hiddenWhileAnyPluginHides() {
    final @NotNull MapPlayersImpl players = new MapPlayersImpl(_ -> false);
    final @NotNull Plugin vanish = TestPlugins.named("Vanish");
    final @NotNull Plugin arena = TestPlugins.named("Arena");
    final @NotNull Player alex = player(UUID.randomUUID());
    assertFalse(players.hidden(alex));

    players.hide(vanish, alex.getUniqueId());
    players.hide(arena, alex.getUniqueId());
    players.show(vanish, alex.getUniqueId());
    assertTrue(players.hidden(alex));

    players.forget(arena);
    assertFalse(players.hidden(alex));
  }
}
