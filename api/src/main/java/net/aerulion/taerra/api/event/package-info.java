/**
 * Events TAERRA fires, listened to through {@link net.aerulion.taerra.api.event.Events}.
 *
 * <p>Every event fires on the server thread. Most report a change after it was saved, wherever it
 * came from: the web map, the mod, a command or TAERRA itself. {@link
 * net.aerulion.taerra.api.event.web.WebTeleportEvent} fires before its teleport and can stop it.
 */
package net.aerulion.taerra.api.event;
