package net.aerulion.taerra.icon;

import java.awt.image.BufferedImage;
import java.util.Set;
import net.aerulion.taerra.api.marker.MarkerIcons;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.Keys;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public record MarkerIconsImpl(@NotNull Platform platform, @NotNull MarkerIconStore icons)
    implements MarkerIcons {

  @Override
  public void register(
      final @NotNull String key, final @NotNull BufferedImage image, final @NotNull String label) {
    final @NotNull Identifier parsed = Identifier.parse(Keys.require(key));
    final @NotNull String namespace = parsed.getNamespace();
    if (namespace.equals("taerra")
        || namespace.equals(Identifier.DEFAULT_NAMESPACE)
        || !this.platform.installed(namespace)) {
      throw new IllegalArgumentException(
          "Register icons in your plugin's or mod's namespace, not " + key);
    }
    if (parsed.getPath().contains("/")) {
      throw new IllegalArgumentException("Icon keys have no /, got " + key);
    }
    this.icons.register(key, image, label);
  }

  @Override
  public boolean unregister(final @NotNull String key) {
    return this.icons.unregister(key::equals);
  }

  @Override
  public boolean exists(final @NotNull String key) {
    return this.icons.exists(key);
  }

  @Override
  public @NotNull Set<String> keys() {
    return this.icons.keys();
  }

  public void forget(final @NotNull String owner) {
    this.icons.unregister(key -> key.startsWith(owner + ":"));
  }
}
