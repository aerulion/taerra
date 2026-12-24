package net.aerulion.taerra.api.event.web;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a session ends: its player signs out, ends it from their device list, is signed out by
 * a command, leaves the server with the mod, or loses it to a newer one past the limit of sessions
 * per player. Sessions that simply run out end without this event.
 *
 * @param player the UUID of the player the session belongs to
 * @param inGame whether it is the session the mod holds while its player is in game
 * @param browser the browser the session was opened in, or {@code null} if unknown
 * @param os the operating system the session was opened on, or {@code null} if unknown
 */
public record WebLogoutEvent(
    @NotNull UUID player, boolean inGame, @Nullable String browser, @Nullable String os)
    implements WebSessionEvent {}
