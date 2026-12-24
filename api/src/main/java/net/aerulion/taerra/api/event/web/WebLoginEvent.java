package net.aerulion.taerra.api.event.web;

import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a player signs in to the web map on a device, or joins the server with the mod, after
 * the session is saved.
 *
 * @param player the UUID of the player the session belongs to
 * @param inGame whether it is the session the mod holds while its player is in game
 * @param browser the browser the session was opened in, or {@code null} if unknown
 * @param os the operating system the session was opened on, or {@code null} if unknown
 */
public record WebLoginEvent(
    @NotNull UUID player, boolean inGame, @Nullable String browser, @Nullable String os)
    implements WebSessionEvent {}
