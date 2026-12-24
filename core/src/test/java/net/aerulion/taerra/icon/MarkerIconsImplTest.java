package net.aerulion.taerra.icon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import net.aerulion.taerra.api.marker.MarkerIcons;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.testing.TestPlatform;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkerIconsImplTest {

  @TempDir File folder;

  @Test
  @DisplayName("plugins register 8 × 8 icons only in their own namespace and remove only their own")
  void pluginIcons() {
    final @NotNull TestPlatform platform = new TestPlatform(this.folder);
    final @NotNull MarkerIconStore store =
        new MarkerIconStore(platform, new MapLayers(), this.folder);
    store.load();
    final @NotNull MarkerIconsImpl icons = new MarkerIconsImpl(platform, store);
    final @NotNull BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
    final @NotNull String key = "towns:spawn";

    icons.register(key, image, "Town spawn");
    assertTrue(icons.exists(key));
    assertThrows(
        IllegalArgumentException.class,
        () -> icons.register(MarkerIcons.builtIn("home"), image, "Home"));
    assertThrows(
        IllegalArgumentException.class,
        () -> icons.register(TestPlatform.MISSING + ":spawn", image, "Spawn"));
    assertThrows(
        IllegalArgumentException.class,
        () -> icons.register("towns:spawn/big", image, "Big spawn"));
    assertThrows(
        IllegalArgumentException.class,
        () -> icons.register(key, new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "Big"));
    assertFalse(icons.unregister(MarkerIcons.builtIn("home")));
    assertTrue(icons.unregister(key));
    assertFalse(icons.exists(key));

    icons.register(key, image, "Town spawn");
    icons.forget("town");
    assertTrue(icons.exists(key));
    icons.forget("towns");
    assertFalse(icons.exists(key));
  }
}
