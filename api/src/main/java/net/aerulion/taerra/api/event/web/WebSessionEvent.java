package net.aerulion.taerra.api.event.web;

import java.util.UUID;
import net.aerulion.taerra.api.event.TaerraEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An event about one web map session: a player signed in on one device, through a {@code /taerra
 * login} link, a pairing code, or the mod while its player is in game.
 */
@ApiStatus.NonExtendable
public interface WebSessionEvent extends TaerraEvent {

  /**
   * Returns the player the session belongs to.
   *
   * @return the player's UUID
   */
  @NotNull
  UUID player();

  /**
   * Returns whether this is the session the mod holds while its player is in game, which opens when
   * they join with the mod and ends when they leave.
   *
   * @return {@code true} for the mod's in-game session
   */
  boolean inGame();

  /**
   * Returns the browser the session was opened in, like {@code Firefox}.
   *
   * @return the browser, or {@code null} if unknown or the session is the mod's
   */
  @Nullable
  String browser();

  /**
   * Returns the operating system the session was opened on, like {@code Windows}.
   *
   * @return the operating system, or {@code null} if unknown or the session is the mod's
   */
  @Nullable
  String os();
}
