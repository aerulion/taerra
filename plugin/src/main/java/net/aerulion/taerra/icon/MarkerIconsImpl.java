package net.aerulion.taerra.icon;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.aerulion.taerra.api.marker.MarkerIcons;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public record MarkerIconsImpl(@NotNull Plugin plugin, @NotNull MarkerIconStore icons)
    implements MarkerIcons, Listener {

  @Override
  public void register(
      final @NotNull NamespacedKey key,
      final @NotNull BufferedImage image,
      final @NotNull String label) {
    if (key.getNamespace().equals("taerra")
        || key.getNamespace().equals(NamespacedKey.MINECRAFT)
        || Arrays.stream(this.plugin.getServer().getPluginManager().getPlugins())
            .noneMatch(owner ->
                owner.isEnabled()
                    && owner.getName().toLowerCase(Locale.ROOT).equals(key.getNamespace()))) {
      throw new IllegalArgumentException("Register icons in your plugin's namespace, not " + key);
    }
    if (key.getKey().contains("/")) {
      throw new IllegalArgumentException("Icon keys have no /, got " + key);
    }
    this.icons.register(key.asString(), image, label);
  }

  @Override
  public boolean unregister(final @NotNull NamespacedKey key) {
    return this.icons.unregister(key.asString()::equals);
  }

  @Override
  public boolean exists(final @NotNull NamespacedKey key) {
    return this.icons.exists(key.asString());
  }

  @Override
  public @NotNull Set<NamespacedKey> keys() {
    return this.icons.keys().stream()
        .map(NamespacedKey::fromString)
        .filter(Objects::nonNull)
        .collect(Collectors.toUnmodifiableSet());
  }

  @EventHandler
  public void onPluginDisable(final @NotNull PluginDisableEvent event) {
    final @NotNull String namespace = event.getPlugin().getName().toLowerCase(Locale.ROOT) + ":";
    this.icons.unregister(key -> key.startsWith(namespace));
  }
}
