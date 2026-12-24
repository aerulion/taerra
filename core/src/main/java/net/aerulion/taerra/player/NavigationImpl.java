package net.aerulion.taerra.player;

import java.util.UUID;
import net.aerulion.taerra.api.Position;
import net.aerulion.taerra.api.navigation.Navigation;
import net.aerulion.taerra.util.HexColors;
import net.aerulion.taerra.util.Keys;
import net.aerulion.taerra.util.Names;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record NavigationImpl(@NotNull Preferences preferences) implements Navigation {

  @Override
  public void set(
      final @NotNull UUID player,
      final @NotNull String label,
      final @NotNull String world,
      final @NotNull Position target,
      final int color) {
    final @Nullable String name = Names.of(label);
    if (name == null) {
      throw new IllegalArgumentException("Not a valid navigation label: " + label);
    }
    this.preferences.navigate(
        player,
        new net.aerulion.taerra.player.Navigation(
            name,
            Keys.require(world),
            target.x(),
            target.y(),
            target.z(),
            HexColors.format(color),
            null));
  }

  @Override
  public void clear(final @NotNull UUID player) {
    this.preferences.navigate(player, null);
  }
}
