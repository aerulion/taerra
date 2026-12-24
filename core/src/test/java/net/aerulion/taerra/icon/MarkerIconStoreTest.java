package net.aerulion.taerra.icon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.testing.TestPlatform;
import net.aerulion.taerra.util.Keys;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkerIconStoreTest {

  private final @NotNull MapLayers markers = new MapLayers();
  @TempDir Path folder;

  private static byte @NotNull [] png(final int size) throws IOException {
    final @NotNull BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(3, 4, 0xFFFF0000);
    final @NotNull ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(image, "png", out);
    return out.toByteArray();
  }

  private @NotNull MarkerIconStore icons() {
    final @NotNull MarkerIconStore icons =
        new MarkerIconStore(
            new TestPlatform(this.folder.toFile()),
            this.markers,
            this.folder.resolve("icons").toFile());
    icons.load();
    return icons;
  }

  @Test
  @DisplayName("every built-in icon ships with the plugin")
  void builtIns() {
    final @NotNull MarkerIconStore icons = icons();

    for (final @NotNull String name : MarkerIconStore.BUILT_IN) {
      final MarkerIconStore.Icon icon = icons.icon(Keys.builtInIcon(name));
      assertNotNull(icon, name);
      assertNotNull(MarkerIconStore.decode(icon.png()), name);
      assertTrue(icon.tint(), name);
    }
  }

  @Test
  @DisplayName("an uploaded icon is kept across restarts under its name until it is deleted")
  void uploadRenameDelete() throws IOException {
    final MarkerIconStore.@NotNull Result uploaded = icons().upload(" Town Hall ", png(8));
    assertEquals(MarkerIconStore.Outcome.SAVED, uploaded.outcome());
    final @NotNull String key = uploaded.icon().key();
    assertTrue(key.startsWith("taerra:upload-"));

    final @NotNull MarkerIconStore restarted = icons();
    assertEquals("Town Hall", restarted.icon(key).label());
    assertEquals(
        MarkerIconStore.Outcome.SAVED, restarted.update(key, "Guild Hall", null).outcome());
    assertEquals("Guild Hall", icons().icon(key).label());

    assertTrue(restarted.delete(key));
    assertFalse(restarted.exists(key));
    assertFalse(icons().exists(key));
    assertEquals(List.of("icons.yml"), List.of(this.folder.resolve("icons").toFile().list()));
  }

  @Test
  @DisplayName("uploads must be named, unique and an 8 × 8 PNG")
  void rejectsBadUploads() throws IOException {
    final @NotNull MarkerIconStore icons = icons();
    icons.upload("Mine", png(8));

    assertEquals(MarkerIconStore.Outcome.SAVED, icons.upload("Small", png(8)).outcome());
    assertEquals(MarkerIconStore.Outcome.BAD_IMAGE, icons.upload("Big", png(16)).outcome());
    assertEquals(
        MarkerIconStore.Outcome.BAD_IMAGE, icons.upload("Text", "not a png".getBytes()).outcome());
    assertEquals(MarkerIconStore.Outcome.BAD_NAME, icons.upload("<script>", png(8)).outcome());
    assertEquals(MarkerIconStore.Outcome.TAKEN, icons.upload("mine", png(8)).outcome());
    assertEquals(
        MarkerIconStore.Outcome.NOT_FOUND,
        icons.update(Keys.builtInIcon("home"), "Home", null).outcome());
    assertFalse(icons.delete(Keys.builtInIcon("home")));
  }

  @Test
  @DisplayName("an icon counts the points showing it and the layers using it as their default")
  void uses() throws IOException {
    final @NotNull MarkerIconStore icons = icons();
    final @NotNull String key = icons.upload("Shop", png(8)).icon().key();
    this.markers
        .layer("shops", "Shops")
        .set(
            new MapMarker(
                "bakery", "minecraft:overworld", new MapMarker.Point(Vec3.ZERO, key), "Bakery"));

    assertEquals(Map.of(key, 2), icons.uses(List.of(key)));
    assertTrue(new File(this.folder.toFile(), "icons/icons.yml").isFile());
  }

  @Test
  @DisplayName("an icon is tinted only if its visible pixels are all pure white or all pure black")
  void tint() {
    final @NotNull BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
    assertFalse(MarkerIconStore.monochrome(image), "empty");
    image.setRGB(0, 0, 0xFFFFFFFF);
    image.setRGB(1, 0, 0x80FFFFFF);
    assertTrue(MarkerIconStore.monochrome(image), "white");
    image.setRGB(2, 0, 0xFF000000);
    assertFalse(MarkerIconStore.monochrome(image), "white and black");
    image.setRGB(0, 0, 0xFF000000);
    image.setRGB(1, 0, 0x80000000);
    assertTrue(MarkerIconStore.monochrome(image), "black");
    image.setRGB(3, 0, 0xFF010101);
    assertFalse(MarkerIconStore.monochrome(image), "nearly black");
  }
}
