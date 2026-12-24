package net.aerulion.taerra.bootstrap;

import com.mojang.brigadier.tree.LiteralCommandNode;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.aerulion.taerra.api.ApiProvider;
import net.aerulion.taerra.api.event.web.WebLoginEvent;
import net.aerulion.taerra.api.event.web.WebLogoutEvent;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.chat.RenderFeedback;
import net.aerulion.taerra.command.ConfigSubCommand;
import net.aerulion.taerra.command.DebugSubCommand;
import net.aerulion.taerra.command.DevicesSubCommand;
import net.aerulion.taerra.command.ImportSubCommand;
import net.aerulion.taerra.command.LimitSubCommand;
import net.aerulion.taerra.command.LoginSubCommand;
import net.aerulion.taerra.command.LogoutSubCommand;
import net.aerulion.taerra.command.ModSubCommand;
import net.aerulion.taerra.command.RenderSubCommand;
import net.aerulion.taerra.command.StatusSubCommand;
import net.aerulion.taerra.command.TaerraCommands;
import net.aerulion.taerra.command.WaypointSubCommand;
import net.aerulion.taerra.config.ConfigEditor;
import net.aerulion.taerra.config.LiveSettings;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.config.WebSettings;
import net.aerulion.taerra.diagnostics.DebugReport;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.icon.MarkerIconStore;
import net.aerulion.taerra.icon.MarkerIconsImpl;
import net.aerulion.taerra.limit.WorldLimits;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MarkerRegistryImpl;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.player.NavigationImpl;
import net.aerulion.taerra.player.PlayerFiles;
import net.aerulion.taerra.player.Preferences;
import net.aerulion.taerra.region.MapRegions;
import net.aerulion.taerra.region.RegionDiscoveries;
import net.aerulion.taerra.region.RegionDiscovery;
import net.aerulion.taerra.region.RegionEditor;
import net.aerulion.taerra.region.RegionVisibility;
import net.aerulion.taerra.region.RegionsImpl;
import net.aerulion.taerra.rendering.RenderService;
import net.aerulion.taerra.rendering.block.Fluids;
import net.aerulion.taerra.rendering.color.BiomeTintMapperImpl;
import net.aerulion.taerra.rendering.color.BlockDataStore;
import net.aerulion.taerra.rendering.color.BlockDataStoreImpl;
import net.aerulion.taerra.rendering.color.Colormaps;
import net.aerulion.taerra.rendering.color.MapColorResolver;
import net.aerulion.taerra.rendering.color.MapColorResolverImpl;
import net.aerulion.taerra.rendering.iso.IsoTileRendererImpl;
import net.aerulion.taerra.rendering.iso.IsoTileService;
import net.aerulion.taerra.rendering.iso.IsoTileServiceImpl;
import net.aerulion.taerra.rendering.pipeline.TileGeneratorService;
import net.aerulion.taerra.rendering.pipeline.TileGeneratorServiceImpl;
import net.aerulion.taerra.rendering.queue.ChangeBuffer;
import net.aerulion.taerra.rendering.queue.ChangeBufferImpl;
import net.aerulion.taerra.rendering.queue.RenderQueue;
import net.aerulion.taerra.rendering.queue.RenderQueueImpl;
import net.aerulion.taerra.rendering.queue.RenderQueueStoreImpl;
import net.aerulion.taerra.rendering.queue.WorldChanges;
import net.aerulion.taerra.rendering.sample.ChunkColumnsCache;
import net.aerulion.taerra.rendering.sample.ChunkColumnsCacheImpl;
import net.aerulion.taerra.rendering.style.MapStyle;
import net.aerulion.taerra.rendering.topdown.TopDownTileRendererImpl;
import net.aerulion.taerra.storage.MapImageExports;
import net.aerulion.taerra.storage.TileCache;
import net.aerulion.taerra.storage.TileCacheImpl;
import net.aerulion.taerra.storage.TileStorage;
import net.aerulion.taerra.storage.TileStorageImpl;
import net.aerulion.taerra.util.HexColors;
import net.aerulion.taerra.util.MainThread;
import net.aerulion.taerra.util.Throwables;
import net.aerulion.taerra.waypoint.DynmapImport;
import net.aerulion.taerra.waypoint.PersonalWaypoints;
import net.aerulion.taerra.waypoint.WaypointEditor;
import net.aerulion.taerra.waypoint.WaypointsApiImpl;
import net.aerulion.taerra.waypoint.WaypointsImpl;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.aerulion.taerra.web.auth.PlayerGrants;
import net.aerulion.taerra.web.auth.WebSessions;
import net.aerulion.taerra.web.http.TaerraWebServer;
import net.aerulion.taerra.web.http.TaerraWebServerImpl;
import net.aerulion.taerra.web.marker.RegionMarkers;
import net.aerulion.taerra.web.player.MapPlayersImpl;
import net.aerulion.taerra.web.player.PlayerPositionBroadcaster;
import net.aerulion.taerra.web.player.PlayerPositionBroadcasterImpl;
import net.aerulion.taerra.web.socket.MapWebSocketHandler;
import net.aerulion.taerra.web.socket.MapWebSocketHandlerImpl;
import net.aerulion.taerra.web.socket.SocketMessage;
import net.aerulion.taerra.web.socket.TileUpdateBroadcaster;
import net.aerulion.taerra.web.socket.TileUpdateBroadcasterImpl;
import net.aerulion.taerra.world.Teleports;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MapServer {

  private static final long QUEUE_SAVE_INTERVAL_TICKS = 20L * 60L * 5L;
  private static final long WEB_RESTART_DELAY_SECONDS = 1L;
  private static final @NotNull String DEATH = "taerra.waypoint.death";

  private final @NotNull Platform platform;
  private final @NotNull Host host;
  private final @NotNull EventsImpl events;
  private final @NotNull TaerraConfig config;
  private final @NotNull MapLayers layers;
  private final @NotNull WebSettings webSettings;
  private final @NotNull MapRegions regions;
  private final @NotNull PlayerFiles playerFiles;
  private final @NotNull RegionDiscoveries discoveries;
  private final @NotNull WorldLimits worldLimits;
  private final @NotNull ChunkColumnsCache columnsCache;
  private final @NotNull TileStorage tileStorage;
  private final @NotNull TileCache tileCache;
  private final @NotNull RenderQueue renderQueue;
  private final @NotNull IsoTileService isoTiles;
  private final @NotNull WebSessions sessions;
  private final @NotNull MapWebSocketHandler webSocket;
  private final @NotNull ModHandshake handshake;
  private final @NotNull TileUpdateBroadcaster tileUpdates;
  private final @NotNull TileGeneratorService generator;
  private final @NotNull MarkerIconStore icons;
  private final @NotNull PlayerPositionBroadcaster players;
  private final @NotNull WaypointsImpl waypoints;
  private final @NotNull PersonalWaypoints personalWaypoints;
  private final @NotNull ChangeBuffer changeBuffer;
  private final @NotNull RenderService renders;
  private final @NotNull RenderFeedback renderFeedback;
  private final @NotNull LiveSettings liveSettings;
  private final @NotNull ConfigEditor configEditor;
  private final @NotNull Preferences preferences;
  private final @NotNull TaerraWebServer webServer;
  private final @NotNull WorldChanges worldChanges;
  private final @NotNull RegionDiscovery regionDiscovery;
  private final @NotNull TaerraApiImpl api;
  private @Nullable Translator translations;

  public MapServer(
      final @NotNull TaerraConfig config, final @NotNull MapLayers layers, final @NotNull Host host)
      throws IOException {
    super();
    final @NotNull Platform platform = config.platform();
    this.platform = platform;
    this.host = host;
    this.events = new EventsImpl(platform);
    this.config = config;
    this.layers = layers;
    this.webSettings = new WebSettings(platform);

    Colormaps.load(platform.logger());
    final @NotNull BlockDataStore blockData = new BlockDataStoreImpl(platform.logger());
    final @NotNull MapColorResolver colors =
        new MapColorResolverImpl(platform.logger(), blockData, new BiomeTintMapperImpl());

    this.regions = new MapRegions(platform);
    this.playerFiles = new PlayerFiles(platform);
    this.discoveries = new RegionDiscoveries(this.playerFiles, this.regions);
    final @NotNull RegionVisibility visibility =
        new RegionVisibility(this.regions, this.discoveries);
    this.worldLimits = new WorldLimits(platform);
    this.columnsCache =
        new ChunkColumnsCacheImpl(
            platform, config.maxCacheChunks(), blockData, this.worldLimits, this.regions);
    Fluids.reportUnhandled(platform);

    this.tileStorage = TileStorageImpl.open(platform, config.maxCacheTiles());
    this.tileCache = new TileCacheImpl(this.tileStorage, config.maxCacheTiles());
    this.renderQueue =
        new RenderQueueImpl(
            new RenderQueueStoreImpl(
                platform.dataFolder().toPath().resolve("cache/dirty-tiles.json"),
                platform.logger()));
    this.isoTiles =
        new IsoTileServiceImpl(
            this.columnsCache,
            new IsoTileRendererImpl(colors, MapStyle.ISO_SHADOW_DISTANCE, MapStyle.TOP_FACE_WEIGHT),
            this.regions);

    this.sessions =
        new WebSessions(new File(platform.dataFolder(), "sessions.yml"), platform.logger());
    this.webSocket = new MapWebSocketHandlerImpl(platform, config, this.sessions, this.webSettings);
    this.handshake = new ModHandshake(platform, config, this.webSettings, this.sessions);
    this.tileUpdates = new TileUpdateBroadcasterImpl(platform, this.webSocket);
    this.generator =
        new TileGeneratorServiceImpl(
            platform,
            new TopDownTileRendererImpl(
                colors, MapStyle.TOP_FACE_WEIGHT, MapStyle.TOP_DOWN_SHADOW_DISTANCE),
            this.columnsCache,
            this.isoTiles,
            this.tileCache,
            this.tileStorage,
            this.renderQueue,
            this.tileUpdates,
            this.regions,
            config,
            config.renderThreads());

    this.icons = new MarkerIconStore(platform, layers, new File(platform.dataFolder(), "icons"));
    final @NotNull MapPlayersImpl mapPlayers = new MapPlayersImpl(platform);
    this.players =
        new PlayerPositionBroadcasterImpl(
            platform, config, this.webSocket, this.worldLimits, visibility, mapPlayers::hidden);
    this.waypoints = new WaypointsImpl(platform, this.events, layers, config);
    this.personalWaypoints = new PersonalWaypoints(platform, this.events, layers, this.playerFiles);
    this.changeBuffer = new ChangeBufferImpl(platform, this.renderQueue, config.updateInterval());
    this.renders =
        new RenderService(
            platform,
            this.generator,
            this.renderQueue,
            this.changeBuffer,
            this.columnsCache,
            this.isoTiles,
            this.worldLimits,
            config);
    this.renderFeedback = new RenderFeedback(platform);
    this.liveSettings =
        new LiveSettings(
            platform,
            layers,
            host.integrations(),
            config,
            this.worldLimits,
            this.regions,
            this.generator,
            this.tileCache,
            this.tileStorage,
            this.columnsCache,
            this.changeBuffer,
            this::restartWeb,
            this::refreshMarkers,
            this::webChanged);
    this.configEditor =
        new ConfigEditor(
            config,
            layers,
            this.waypoints,
            this.worldLimits,
            this.renders,
            this.liveSettings::apply,
            this::refreshMarkers,
            revision ->
                this.webSocket.broadcastToConfigurers(
                    SocketMessage.SETTINGS.json("revision", revision)),
            this.icons::exists,
            this.tileStorage);
    this.preferences = new Preferences(this.playerFiles);
    this.webServer =
        new TaerraWebServerImpl(
            config,
            this.webSettings,
            this.tileStorage,
            this.webSocket,
            this.generator,
            layers,
            this.players,
            this.sessions,
            this.handshake,
            this.waypoints,
            this.personalWaypoints,
            this.renders,
            this.renderFeedback,
            new Teleports(platform, this.events),
            new WaypointEditor(
                platform, config, this.waypoints, this.personalWaypoints, this.preferences),
            this.configEditor,
            visibility,
            new RegionEditor(
                platform,
                this.events,
                this.regions,
                this.renders,
                () -> this.webSocket.broadcast(SocketMessage.REGIONS.json())),
            this.preferences,
            this.icons);
    this.worldChanges =
        new WorldChanges(
            this.changeBuffer, this.columnsCache, config, this.isoTiles, host.generating());
    this.regionDiscovery =
        new RegionDiscovery(
            platform,
            this.events,
            config,
            this.regions,
            this.discoveries,
            this.handshake,
            (uuid, name) ->
                this.webSocket.sendTo(
                    uuid,
                    name.isEmpty()
                        ? SocketMessage.REGIONS.json()
                        : SocketMessage.REGIONS.json("discovered", name)));
    this.api =
        new TaerraApiImpl(
            platform,
            this.events,
            new MarkerRegistryImpl(platform, layers),
            new MarkerIconsImpl(platform, this.icons),
            new RegionsImpl(
                this.regions,
                this.discoveries,
                (uuid, region) -> this.regionDiscovery.discover(uuid, region, false)),
            new WaypointsApiImpl(platform, this.waypoints, this.personalWaypoints),
            new NavigationImpl(this.preferences),
            mapPlayers,
            this.webSettings,
            this.worldChanges);
  }

  public void start() {
    this.translations = Messages.registerTranslations();
    this.sessions.days(this.webSettings::sessionDays);
    this.sessions.load();
    this.sessions.onChange(this.webSocket::revalidate);
    this.sessions.onDevices(uuid -> this.webSocket.sendTo(uuid, SocketMessage.DEVICES.json()));
    this.sessions.onLogin((session, game) ->
        this.events.fire(new WebLoginEvent(session.uuid(), game, session.browser(), session.os())));
    this.sessions.onLogout((session, game) ->
        this.events.fire(
            new WebLogoutEvent(session.uuid(), game, session.browser(), session.os())));
    PlayerGrants.start(this.platform, this.config, this.sessions);
    this.icons.load();
    this.icons.onChange(() -> this.webSocket.broadcast(SocketMessage.ICONS.json()));
    this.waypoints.load();
    this.configEditor.start();
    this.preferences.onNavigation((player, target) ->
        this.webSocket.sendTo(player, SocketMessage.NAVIGATION.json("target", target)));
    this.preferences.onWaypointColor((player, rgb) ->
        this.webSocket.sendTo(
            player, SocketMessage.WAYPOINT_COLOR.json("color", HexColors.format(rgb))));
    this.webServer.start();
    this.tileUpdates.start();
    this.generator.start();
    this.platform.repeatAsync(
        this.renderQueue::save, QUEUE_SAVE_INTERVAL_TICKS, QUEUE_SAVE_INTERVAL_TICKS);
    this.changeBuffer.start();
    this.players.start();
    this.liveSettings.startLayers();
    this.layers.layer(RegionMarkers.LAYER, RegionMarkers.LABEL);
    this.regionDiscovery.start();
    ApiProvider.start(this.api, this.platform.logger());
  }

  public void stop() {
    ApiProvider.stop(this.api);
    this.events.stop();
    step("stop player updates", this.players::stop);
    step("queue world changes", this.changeBuffer::stop);
    step("stop tile updates", this.tileUpdates::stop);
    step("stop the web server", this.webServer::stop);
    step("stop the renderer", this.generator::shutdown);
    step(
        "save the render queue",
        () -> {
          this.renderQueue.close();
          if (this.renderQueue.size() > 0) {
            this.platform
                .logger()
                .info("Saved " + this.renderQueue.size() + " queued tiles for the next start");
          }
        });
    this.tileCache.clear();
    step("close the tile storage", this.tileStorage::close);
    step("save player data", this.playerFiles::saveAll);
    final @Nullable Translator translations = this.translations;
    if (translations != null) {
      GlobalTranslator.translator().removeSource(translations);
    }
  }

  public void forget(final @NotNull String owner) {
    this.api.forget(owner.toLowerCase(Locale.ROOT));
  }

  private void step(final @NotNull String step, final @NotNull Runnable action) {
    try {
      action.run();
    } catch (final Exception e) {
      this.platform
          .logger()
          .log(Level.SEVERE, "Failed to " + step + ": " + Throwables.describe(e), e);
    }
  }

  private void restartWeb() {
    CompletableFuture.delayedExecutor(
            WEB_RESTART_DELAY_SECONDS, TimeUnit.SECONDS, this.platform::runAsync)
        .execute(() -> {
          this.webServer.restart();
          MainThread.run(this.platform, this.handshake::greetAgain);
        });
  }

  private void webChanged() {
    this.webSocket.broadcast(SocketMessage.CONFIG.json());
    MainThread.run(this.platform, this.handshake::greetAgain);
  }

  private void refreshMarkers() {
    this.webServer.refreshMarkers();
  }

  public @NotNull Map<LiteralCommandNode<CommandSourceStack>, List<String>> commands() {
    return TaerraCommands.nodes(
        this.platform,
        List.of(
            new StatusSubCommand(
                this.platform,
                this.generator,
                this.tileCache,
                this.isoTiles,
                this.columnsCache,
                this.tileStorage),
            new RenderSubCommand(
                this.platform,
                this.renders,
                this.renderFeedback,
                new MapImageExports(this.platform, this.tileStorage)),
            new LimitSubCommand(
                this.platform, this.configEditor, this.renderFeedback, this.worldLimits),
            new WaypointSubCommand(this.platform, this.waypoints),
            new ConfigSubCommand(
                this.platform,
                this.configEditor,
                this.config,
                this.layers,
                this.icons,
                this.renderFeedback),
            new ImportSubCommand(
                this.platform,
                new DynmapImport(this.host.imports(), this.host.worldId(), this.waypoints)),
            new LoginSubCommand(this.platform, this.webSettings, this.config, this.sessions),
            new LogoutSubCommand(this.platform, this.sessions),
            new DevicesSubCommand(this.platform, this.sessions),
            new ModSubCommand(this.platform, this.handshake),
            new DebugSubCommand(
                this.platform,
                new DebugReport(
                    this.host.name(),
                    this.host.plugins(),
                    this.webSettings,
                    this.webServer::running,
                    this.config,
                    this.generator,
                    this.handshake))));
  }

  public void died(final @NotNull ServerPlayer player) {
    if (!this.platform.has(player, TaerraPermission.WAYPOINT_PERSONAL.node())
        || !this.platform.has(player, TaerraPermission.WAYPOINT_DEATH.node())) {
      return;
    }
    final @Nullable Locale locale = Translator.parseLocale(player.clientInformation().language());
    this.personalWaypoints.died(
        player.getUUID(),
        player.level(),
        player.blockPosition(),
        Messages.plain(DEATH, locale == null ? Locale.US : locale),
        Messages.plainInEveryLocale(DEATH));
  }

  public @NotNull WebSettings webSettings() {
    return this.webSettings;
  }

  public @NotNull WebSessions sessions() {
    return this.sessions;
  }

  public @NotNull ModHandshake handshake() {
    return this.handshake;
  }

  public @NotNull RenderService renders() {
    return this.renders;
  }

  public @NotNull WorldChanges worldChanges() {
    return this.worldChanges;
  }

  public record Host(
      @NotNull String name,
      @NotNull Supplier<String> plugins,
      @NotNull LiveSettings.Integrations integrations,
      @NotNull Predicate<ServerLevel> generating,
      @NotNull File imports,
      @NotNull Function<String, @Nullable String> worldId) {}
}
