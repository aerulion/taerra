package net.aerulion.taerra.web.auth;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.player.PlayerAvatars;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ModHandshake {

  public static final @NotNull String CHANNEL = "taerra:web";

  public static final int PROTOCOL = 8;

  private static final int MAX_VERSION_LENGTH = 64;

  private final @NotNull Platform platform;
  private final @NotNull TaerraConfig config;
  private final @NotNull WebSettings web;
  private final @NotNull WebSessions sessions;
  private final @NotNull ObjectMapper mapper = new ObjectMapper();
  private final @NotNull Map<UUID, Map<String, Object>> greetings = new ConcurrentHashMap<>();
  private final @NotNull Map<UUID, String> tokens = new ConcurrentHashMap<>();
  private final @NotNull Map<UUID, String> versions = new ConcurrentHashMap<>();
  private final @NotNull Map<UUID, Integer> protocols = new ConcurrentHashMap<>();

  public ModHandshake(
      final @NotNull Platform platform,
      final @NotNull TaerraConfig config,
      final @NotNull WebSettings web,
      final @NotNull WebSessions sessions) {
    super();
    this.platform = platform;
    this.config = config;
    this.web = web;
    this.sessions = sessions;
  }

  public void greet(final @NotNull ServerPlayer player) {
    final @Nullable Map<String, Object> hello = hello(player);
    if (hello != null) {
      this.greetings.put(player.getUUID(), hello);
      send(player, hello);
    }
  }

  public void greetAgain() {
    for (final @NotNull ServerPlayer player : this.platform.server().getPlayerList().getPlayers()) {
      final @Nullable Map<String, Object> hello =
          this.platform.hasMod(player) ? hello(player) : null;
      if (hello != null && !hello.equals(this.greetings.put(player.getUUID(), hello))) {
        send(player, hello);
      }
    }
  }

  private @Nullable Map<String, Object> hello(final @NotNull ServerPlayer player) {
    if (this.web.publicUrl().isEmpty() && !this.platform.reaches(player, this.web.host())) {
      return null;
    }
    final @NotNull Map<String, Object> hello = new HashMap<>();
    hello.put("protocol", PROTOCOL);
    hello.put("url", this.web.publicUrl());
    hello.put("port", this.web.port());
    final @Nullable String token = token(player);
    if (token != null) {
      hello.put("token", token);
    }
    return hello;
  }

  public void left(final @NotNull UUID player) {
    this.sessions.end(this.tokens.remove(player));
    this.greetings.remove(player);
    this.versions.remove(player);
    this.protocols.remove(player);
  }

  public void answered(final @NotNull UUID player, final byte @NotNull [] message) {
    final @NotNull JsonNode answer;
    try {
      answer = this.mapper.readTree(message);
    } catch (final IOException e) {
      return;
    }
    this.protocols.put(player, answer.path("protocol").asInt(0));
    final @NotNull String version = answer.path("version").asText("");
    if (version.length() <= MAX_VERSION_LENGTH && version.matches("[\\w.+-]+")) {
      this.versions.put(player, version);
    }
  }

  public @Nullable String version(final @NotNull UUID player) {
    return this.versions.get(player);
  }

  public boolean isMod(final @Nullable String token) {
    return token != null && this.tokens.containsValue(token);
  }

  public boolean discovered(final @NotNull ServerPlayer player, final @NotNull String region) {
    if (this.protocols.getOrDefault(player.getUUID(), 0) != PROTOCOL) {
      return false;
    }
    send(player, Map.of("discovered", region));
    return true;
  }

  private void send(
      final @NotNull ServerPlayer player, final @NotNull Map<String, Object> message) {
    try {
      this.platform.sendToMod(player, this.mapper.writeValueAsBytes(message));
    } catch (final JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }

  private @Nullable String token(final @NotNull ServerPlayer player) {
    if (!this.platform.has(player, TaerraPermission.LOGIN.node())) {
      return null;
    }
    return this.tokens.computeIfAbsent(
        player.getUUID(),
        uuid -> {
          final @NotNull String token =
              this.sessions.open(uuid, player.getGameProfile().name(), PlayerAvatars.skin(player));
          this.sessions.grant(uuid, PlayerGrants.of(this.platform, player, this.config));
          return token;
        });
  }
}
