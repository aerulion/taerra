package net.aerulion.taerra.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.Locale;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.permission.TaerraPermission;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FabricBackendTest {

  @BeforeAll
  static void boot() {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
  }

  @Test
  @DisplayName("a message reaches vanilla chat translated, with its link")
  void chat() {
    final @NotNull Translator translations = Messages.registerTranslations();
    try {
      final @NotNull Component message =
          FabricChat.vanilla(
              Messages.link("https://taerra.dev", Messages.tr("login.open")), Locale.GERMAN);
      assertEquals(Messages.plain("taerra.login.open", Locale.GERMAN), message.getString());
      final @NotNull ClickEvent click = message.getStyle().getClickEvent();
      assertEquals(
          "https://taerra.dev", assertInstanceOf(ClickEvent.OpenUrl.class, click).uri().toString());
    } finally {
      GlobalTranslator.translator().removeSource(translations);
    }
  }

  @Test
  @DisplayName("a singleplayer owner runs the map, but teleports and sees fog only with cheats")
  void owner() {
    assertTrue(FabricPermissions.ownerHas(TaerraPermission.CONFIG.node(), false));
    assertTrue(FabricPermissions.ownerHas(TaerraConfig.layerPermission("chunks"), false));
    assertFalse(FabricPermissions.ownerHas(TaerraPermission.TELEPORT.node(), false));
    assertFalse(FabricPermissions.ownerHas(TaerraPermission.SEE_FOG.node(), false));
    assertTrue(FabricPermissions.ownerHas(TaerraPermission.TELEPORT.node(), true));
    assertFalse(FabricPermissions.ownerHas(TaerraPermission.HIDE.node(), true));
  }

  @Test
  @DisplayName("permission nodes keep their names as identifiers")
  void identifiers() {
    assertEquals(
        "taerra:render.world",
        String.valueOf(FabricPermissions.identifier(TaerraPermission.RENDER_WORLD.node())));
    assertEquals(
        "taerra:world.minecraft.the_end",
        String.valueOf(
            FabricPermissions.identifier(TaerraConfig.worldPermission("minecraft:the_end"))));
  }

  @ParameterizedTest
  @ValueSource(strings = {"127.0.0.1", "::1", "::"})
  @DisplayName("a port another program holds on any localhost address makes way for a free one")
  void port(final @NotNull String holder) throws IOException {
    assumeTrue(FabricPlatform.binds(holder, 0), holder + " is not available here");
    try (final @NotNull ServerSocket taken =
            new ServerSocket(0, 1, InetAddress.getByName(holder))) {
      final int open = FabricPlatform.openPort("127.0.0.1", taken.getLocalPort());
      assertNotEquals(taken.getLocalPort(), open);
      assertTrue(open > 0);
    }
  }
}
