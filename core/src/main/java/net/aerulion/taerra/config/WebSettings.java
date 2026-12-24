package net.aerulion.taerra.config;

import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.Names;
import net.aerulion.taerra.web.auth.WebSessions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WebSettings {

  private static final int DEFAULT_PORT = 8100;

  private final @NotNull Platform platform;

  public WebSettings(final @NotNull Platform platform) {
    super();
    this.platform = platform;
  }

  public @NotNull String host() {
    return this.platform.config().getString("web.host", "0.0.0.0");
  }

  public int port() {
    return this.platform.webPort(this.platform.config().getInt("web.port", DEFAULT_PORT));
  }

  public @NotNull String publicUrl() {
    return this.platform.config().getString("web.public-url", "").strip().replaceAll("/+$", "");
  }

  public @NotNull String baseUrl() {
    final @NotNull String configured = publicUrl();
    if (!configured.isEmpty()) {
      return configured;
    }
    final @Nullable String ip = this.platform.server().getLocalIp();
    return "http://" + (ip == null || ip.isBlank() ? "localhost" : ip) + ":" + port();
  }

  public int sessionDays() {
    return Math.clamp(
        this.platform.config().getInt("web.session-days", WebSessions.DEFAULT_DAYS),
        0,
        WebSessions.MAX_DAYS);
  }

  public @NotNull String name() {
    final @Nullable String name = Names.of(rawName());
    return name == null ? "" : name;
  }

  public boolean nameRejected() {
    return !rawName().isBlank() && name().isEmpty();
  }

  private @NotNull String rawName() {
    return this.platform.config().getString("web.name", "");
  }
}
