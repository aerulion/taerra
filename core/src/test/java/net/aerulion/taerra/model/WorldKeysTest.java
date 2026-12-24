package net.aerulion.taerra.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldKeysTest {

  @Test
  @DisplayName("a dimension key reads as words, whatever its namespace")
  void displayNameReadsAsWords() {
    assertEquals("Overworld", WorldKeys.displayName("overworld"));
    assertEquals("The Nether", WorldKeys.displayName("the_nether"));
    assertEquals("Mining World", WorldKeys.displayName("mining_world"));
    assertEquals("Maps Spawn", WorldKeys.displayName("maps/spawn"));
  }
}
