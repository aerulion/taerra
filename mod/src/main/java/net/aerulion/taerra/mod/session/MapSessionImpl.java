package net.aerulion.taerra.mod.session;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.logging.LogUtils;
import java.net.URI;
import net.aerulion.taerra.mod.config.Settings;
import net.aerulion.taerra.mod.util.Toasts;
import net.aerulion.taerra.mod.web.WebClientImpl;
import net.aerulion.taerra.mod.web.WebMap;
import net.aerulion.taerra.mod.web.WebMapImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class MapSessionImpl implements MapSession {

  private static final Logger LOGGER = LogUtils.getLogger();

  private final int protocol;
  private final Settings settings;
  private @Nullable WebMap map;
  private @Nullable Component unavailable;
  private @Nullable String greeting;

  public MapSessionImpl(final int protocol, final Settings settings) {
    this.protocol = protocol;
    this.settings = settings;
  }

  static @NotNull String baseUrl(final @NotNull JsonObject handshake) {
    final String url = handshake.has("url") ? handshake.get("url").getAsString() : "";
    if (!url.isBlank()) {
      final @NotNull URI address = URI.create(url);
      final @NotNull String scheme = String.valueOf(address.getScheme());
      if ((!scheme.equals("http") && !scheme.equals("https"))
          || address.getRawQuery() != null
          || address.getRawFragment() != null) {
        throw new IllegalArgumentException("not an http(s) address: " + url);
      }
      return url;
    }
    final @Nullable ServerData server = Minecraft.getInstance().getCurrentServer();
    @NotNull
    String host = server == null ? "localhost" : ServerAddress.parseString(server.ip).getHost();
    if (host.contains(":")) {
      host = "[" + host + "]";
    }
    return "http://" + host + ":" + handshake.get("port").getAsInt();
  }

  @Override
  public @Nullable WebMap map() {
    return this.map;
  }

  @Override
  public @NotNull Component unavailable() {
    return this.unavailable != null
        ? this.unavailable
        : Component.translatable("taerra.unavailable");
  }

  @Override
  public void connect(final @NotNull HandshakePayload handshake) {
    if (this.map != null && handshake.json().equals(this.greeting)) {
      return;
    }
    this.unavailable = null;
    this.greeting = handshake.json();
    final JsonObject json;
    final int protocol;
    final String base;
    try {
      json = JsonParser.parseString(handshake.json()).getAsJsonObject();
      protocol = json.has("protocol") ? json.get("protocol").getAsInt() : 0;
      base = protocol == this.protocol ? baseUrl(json) : "";
    } catch (final RuntimeException e) {
      LOGGER.warn("TAERRA: ignoring a malformed handshake: {}", e.toString());
      close();
      return;
    }
    if (protocol != this.protocol) {
      close();
      this.unavailable =
          Component.translatable(
              protocol < this.protocol ? "taerra.outdated.plugin" : "taerra.outdated.mod");
      Toasts.show(Component.translatable("taerra.outdated"), this.unavailable);
      return;
    }
    final String token =
        json.get("token") instanceof final @NotNull JsonPrimitive value && value.isString()
            ? value.getAsString()
            : null;
    if (this.map != null) {
      this.map.move(base, token);
      return;
    }
    this.map = new WebMapImpl(new WebClientImpl(base, token), this.settings);
  }

  @Override
  public void close() {
    this.unavailable = null;
    if (this.map != null) {
      this.map.close();
      this.map = null;
    }
  }

  @Override
  public void tick(final String playerWorld) {
    if (this.map != null) {
      this.map.tick(playerWorld);
    }
  }
}
