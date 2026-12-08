package net.aerulion.taerra.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TaerraTest {

  @Test
  @DisplayName("an api-version matches its server version, padded or a prerelease, and only that")
  void versionsMatch() {
    assertEquals(Taerra.trimVersion("26.2"), Taerra.trimVersion("26.2.0"));
    assertEquals(Taerra.trimVersion("26.2.1"), Taerra.trimVersion("26.2.1"));
    assertNotEquals(Taerra.trimVersion("26.2.1"), Taerra.trimVersion("26.2.0"));
    assertNotEquals(Taerra.trimVersion("26.20"), Taerra.trimVersion("26.2.0"));
    assertEquals(Taerra.trimVersion("26.4 Release Candidate 1"), Taerra.trimVersion("26.4.0"));
    assertEquals(Taerra.trimVersion("26.4-rc-1"), Taerra.trimVersion("26.4"));
    assertNotEquals(Taerra.trimVersion("26.4.1 Pre-Release 1"), Taerra.trimVersion("26.4.0"));
  }
}
