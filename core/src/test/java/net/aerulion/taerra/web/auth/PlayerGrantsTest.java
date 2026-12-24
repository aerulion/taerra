package net.aerulion.taerra.web.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlayerGrantsTest {

  @Test
  @DisplayName("an operator who is de-opped while offline keeps only what everyone may do")
  void deopped() {
    assertEquals(
        Set.of("taerra.login"),
        PlayerGrants.offline(
            Set.of(
                "taerra.login",
                "taerra.config",
                "taerra.world.minecraft.the_end",
                WebGrants.MOD,
                WebGrants.OPERATOR),
            false));
  }

  @Test
  @DisplayName("an offline operator keeps their rights, and is known as one from then on")
  void operator() {
    assertEquals(
        Set.of("taerra.config", WebGrants.OPERATOR),
        PlayerGrants.offline(Set.of("taerra.config", WebGrants.MOD), true));
  }

  @Test
  @DisplayName("rights from a permissions plugin stay with a player who never was an operator")
  void granted() {
    assertEquals(Set.of("taerra.config"), PlayerGrants.offline(Set.of("taerra.config"), false));
  }
}
