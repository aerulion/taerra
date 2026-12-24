package net.aerulion.taerra.diagnostics;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.rendering.pipeline.RenderStatusSnapshot;
import net.aerulion.taerra.rendering.pipeline.TileGeneratorService;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DebugReport {

  public static final @NotNull String TITLE = "TAERRA debug";
  public static final @NotNull String PLUGIN_BUG = "bug-plugin.yml";

  private static final @NotNull String NEW_ISSUE = "https://github.com/aerulion/taerra/issues/new";
  private static final int MAX_URL = 6000;

  private final @NotNull String server;
  private final @NotNull Supplier<String> integrations;
  private final @NotNull WebSettings web;
  private final @NotNull BooleanSupplier webRunning;
  private final @NotNull TaerraConfig configuration;
  private final @NotNull TileGeneratorService generator;
  private final @NotNull ModHandshake handshake;

  public DebugReport(
      final @NotNull String server,
      final @NotNull Supplier<String> integrations,
      final @NotNull WebSettings web,
      final @NotNull BooleanSupplier webRunning,
      final @NotNull TaerraConfig configuration,
      final @NotNull TileGeneratorService generator,
      final @NotNull ModHandshake handshake) {
    super();
    this.server = server;
    this.integrations = integrations;
    this.web = web;
    this.webRunning = webRunning;
    this.configuration = configuration;
    this.generator = generator;
    this.handshake = handshake;
  }

  public static @NotNull String issueUrl(
      final @NotNull String template, final @NotNull String debug) {
    final @NotNull String form = NEW_ISSUE + "?template=" + template;
    final @NotNull String filled =
        form + "&debug=" + URLEncoder.encode(debug, StandardCharsets.UTF_8).replace("+", "%20");
    return filled.length() <= MAX_URL ? filled : form;
  }

  public static boolean subpath(final @NotNull String publicUrl) {
    return publicUrl.matches("(?i)https?://[^/]+/.+");
  }

  public @NotNull String text() {
    final @NotNull Runtime runtime = Runtime.getRuntime();
    final @NotNull RenderStatusSnapshot render = this.generator.statusSnapshot();
    final @NotNull String publicUrl = this.web.publicUrl();
    final @NotNull List<String> lines = new ArrayList<>();
    lines.add(TITLE);
    lines.add("Plugin: " + this.configuration.platform().version());
    lines.add("Server: " + this.server);
    lines.add(
        "Java: "
            + System.getProperty("java.version")
            + " ("
            + System.getProperty("java.vendor")
            + ")");
    lines.add(
        "OS: "
            + System.getProperty("os.name")
            + " "
            + System.getProperty("os.version")
            + " ("
            + System.getProperty("os.arch")
            + ")");
    lines.add(
        String.format(
            Locale.ROOT,
            "Memory: %d MB max, %d cores",
            runtime.maxMemory() / (1024 * 1024),
            runtime.availableProcessors()));
    lines.add(
        "Web: "
            + (this.webRunning.getAsBoolean() ? "running" : "not running")
            + " on port "
            + this.web.port()
            + (publicUrl.isEmpty() ? ", no public URL" : ", public URL set")
            + (subpath(publicUrl) ? ", under a subpath" : ""));
    lines.add(
        "Storage: " + this.configuration.platform().config().getString("storage.type", "files"));
    lines.add("Worlds: " + this.configuration.enabledWorlds().size() + " on the map");
    lines.add(
        String.format(
            Locale.ROOT,
            "Renderer: %s, %d base and %d zoom threads, %d tiles queued",
            render.running() ? "running" : "stopped",
            render.baseThreads(),
            render.zoomThreads(),
            render.totalQueuedTiles()));
    lines.add("Integrations: " + or(this.integrations.get()));
    lines.add("Mods: " + or(mods()));
    return String.join("\n", lines);
  }

  private static @NotNull String or(final @NotNull String list) {
    return list.isEmpty() ? "none" : list;
  }

  private @NotNull String mods() {
    return this.configuration.platform().server().getPlayerList().getPlayers().stream()
        .filter(this.configuration.platform()::hasMod)
        .map(this::modVersion)
        .collect(Collectors.groupingBy(version -> version, Collectors.counting()))
        .entrySet()
        .stream()
        .sorted(Map.Entry.comparingByKey())
        .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
        .collect(Collectors.joining(", "));
  }

  private @NotNull String modVersion(final @NotNull ServerPlayer player) {
    final @Nullable String version = this.handshake.version(player.getUUID());
    return version == null ? "unknown" : version;
  }
}
