package net.aerulion.taerra.fabric;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import me.drex.vanish.api.VanishAPI;
import net.aerulion.taerra.fabric.mixin.ChunkMapAccessor;
import net.aerulion.taerra.mod.session.HandshakePayload;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.ChunkLoads;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.util.Throwables;
import net.aerulion.taerra.yaml.YamlFile;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.kyori.adventure.audience.Audience;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class FabricPlatform implements Platform {

  private static final @NotNull String CONFIG = "config.yml";
  private static final @NotNull String OWN_SETTINGS = "taerra-worlds.properties";
  private static final @NotNull List<String> LOCALHOST_IPV6 = List.of("::1", "::");
  private static final int NEARBY_PORTS = 9;
  private static final int SINGLEPLAYER_UPDATE_SECONDS = 30;
  private static final long TICK_MILLIS = 50L;
  private static final long CLOSE_SECONDS = 5L;
  private static final boolean VANISH =
      FabricLoader.getInstance()
          .getModContainer("vanish")
          .flatMap(mod -> mod.findPath("me/drex/vanish/api/VanishAPI.class"))
          .isPresent();

  private final @NotNull MinecraftServer server;
  private final @NotNull File dataFolder;
  private final @NotNull YamlFile config;
  private final @NotNull OwnSettings own;
  private final boolean fresh;
  private final @NotNull List<TickTask> tasks = new CopyOnWriteArrayList<>();
  private final @NotNull ExecutorService workers =
      Executors.newCachedThreadPool(
          Thread.ofPlatform().name("Taerra-Worker-", 0).daemon().factory());
  private final @NotNull ScheduledExecutorService timer =
      Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().name("Taerra-Timer").daemon().factory());
  private int askedPort = -1;
  private int openPort;

  FabricPlatform(final @NotNull MinecraftServer server) {
    super();
    this.server = server;
    this.dataFolder =
        (singleplayer()
                ? server.getWorldPath(new LevelResource(TaerraFabric.MOD_ID))
                : FabricLoader.getInstance().getGameDir().resolve(TaerraFabric.MOD_ID))
            .normalize()
            .toFile();
    final @NotNull File file = new File(this.dataFolder, CONFIG);
    this.fresh = singleplayer() && !file.exists();
    this.config = YamlFile.load(file, shippedConfig());
    this.own =
        new OwnSettings(
            FabricLoader.getInstance().getConfigDir().resolve(OWN_SETTINGS),
            this.dataFolder.getParentFile().getName());
    if (this.fresh) {
      setUpSingleplayer();
    } else if (singleplayer()) {
      resetForeignSettings();
    }
  }

  private static @NotNull String shippedConfig() {
    try {
      return Files.readString(
          FabricLoader.getInstance()
              .getModContainer(TaerraFabric.MOD_ID)
              .flatMap(mod -> mod.findPath(CONFIG))
              .orElseThrow(() -> new IllegalStateException(CONFIG + " is missing from the mod")));
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static int openPort(final @NotNull String host, final int wanted) {
    for (int port = wanted; port <= Math.min(wanted + NEARBY_PORTS, 65535); port++) {
      if (free(host, port)) {
        return port;
      }
    }
    try (final @NotNull ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName(host))) {
      return socket.getLocalPort();
    } catch (final IOException e) {
      return wanted;
    }
  }

  private static boolean free(final @NotNull String host, final int port) {
    return binds(host, port)
        && LOCALHOST_IPV6.stream().allMatch(address -> binds(address, port) || !binds(address, 0));
  }

  private static boolean binds(final @NotNull String host, final int port) {
    try (final @NotNull Socket socket = new Socket()) {
      socket.setReuseAddress(true);
      socket.bind(new InetSocketAddress(InetAddress.getByName(host), port));
      return true;
    } catch (final IOException e) {
      return false;
    }
  }

  private void setUpSingleplayer() {
    final @NotNull List<String> worlds = new ArrayList<>();
    this.server.getAllLevels().forEach(level -> worlds.add(WorldKeys.id(level)));
    this.config.set("web.host", OwnSettings.LOOPBACK);
    this.config.set(
        "rendering.render-threads", Math.max(1, Runtime.getRuntime().availableProcessors() / 4));
    this.config.set("rendering.update-interval", SINGLEPLAYER_UPDATE_SECONDS);
    this.config.set("worlds", worlds);
    try {
      FirstRenders.plan(this, worlds);
    } catch (final IOException e) {
      logger().log(Level.WARNING, "Failed to plan the first render", e);
    }
    saveConfig();
  }

  private void resetForeignSettings() {
    for (final @NotNull String setting : this.own.resetForeign(this.config)) {
      logger()
          .warning(
              "Reset "
                  + setting
                  + ", which was not set in this Minecraft installation. Set it again with /taerra config "
                  + setting);
    }
  }

  boolean fresh() {
    return this.fresh;
  }

  @Override
  public boolean singleplayer() {
    return this.server.isSingleplayer();
  }

  @Override
  public boolean reaches(final @NotNull ServerPlayer player, final @NotNull String host) {
    return !singleplayer()
        || this.server.isSingleplayerOwner(player.nameAndId())
        || !(host.equals("localhost") || host.startsWith("127.") || host.equals("::1"));
  }

  void tick() {
    for (final @NotNull TickTask task : this.tasks) {
      if (task.due()) {
        try {
          task.run();
        } catch (final RuntimeException | LinkageError e) {
          logger().log(Level.WARNING, "A task failed: " + Throwables.describe(e), e);
        }
        if (task.once()) {
          this.tasks.remove(task);
        }
      }
    }
  }

  void later(final @NotNull Runnable task, final long delayTicks) {
    this.tasks.add(new TickTask(task, delayTicks, 0L));
  }

  void close() {
    this.tasks.clear();
    this.timer.shutdownNow();
    this.workers.shutdown();
    try {
      if (!this.workers.awaitTermination(CLOSE_SECONDS, TimeUnit.SECONDS)) {
        logger().warning("Background tasks did not stop in time");
      }
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Override
  public @NotNull Logger logger() {
    return Slf4jHandler.logger();
  }

  @Override
  public @NotNull File dataFolder() {
    return this.dataFolder;
  }

  @Override
  public @NotNull YamlFile config() {
    return this.config;
  }

  @Override
  public void saveConfig() {
    try {
      this.config.save(new File(this.dataFolder, CONFIG));
      if (singleplayer()) {
        this.own.remember(this.config);
      }
    } catch (final IOException e) {
      logger().log(Level.SEVERE, "Failed to save " + CONFIG, e);
    }
  }

  @Override
  public synchronized int webPort(final int configured) {
    if (!singleplayer()) {
      return configured;
    }
    if (configured != this.askedPort) {
      this.openPort = openPort(this.config.getString("web.host", OwnSettings.LOOPBACK), configured);
      this.askedPort = configured;
    }
    return this.openPort;
  }

  @Override
  public @NotNull MinecraftServer server() {
    return this.server;
  }

  @Override
  public boolean installed(final @NotNull String owner) {
    return FabricLoader.getInstance().isModLoaded(owner);
  }

  @Override
  public <T> @NotNull Future<T> callSync(final @NotNull Callable<T> task) {
    final @NotNull FutureTask<T> future = new FutureTask<>(task);
    runSync(future);
    return future;
  }

  @Override
  public void runSync(final @NotNull Runnable task) {
    this.server.schedule(this.server.wrapRunnable(task));
  }

  @Override
  public void runAsync(final @NotNull Runnable task) {
    this.workers.execute(task);
  }

  @Override
  public @Nullable ChunkHolder chunkHolder(
      final @NotNull ServerLevel level, final int chunkX, final int chunkZ) {
    final @Nullable ChunkHolder holder = Platform.super.chunkHolder(level, chunkX, chunkZ);
    return holder == null
        ? ((ChunkMapAccessor) level.getChunkSource().chunkMap)
            .taerra$pendingUnloads()
            .get(ChunkPos.pack(chunkX, chunkZ))
        : holder;
  }

  @Override
  public @NotNull CompletableFuture<?> loadChunk(
      final @NotNull ServerLevel level, final int chunkX, final int chunkZ) {
    final @NotNull ServerChunkCache chunks = level.getChunkSource();
    return chunks.getChunkNow(chunkX, chunkZ) != null
        ? CompletableFuture.completedFuture(null)
        : chunks
            .addTicketAndLoadWithRadius(TicketType.PLAYER_SPAWN, new ChunkPos(chunkX, chunkZ), 0)
            .thenRunAsync(() -> {}, this::runSync);
  }

  @Override
  public void registerWebPermissions(final @NotNull Map<String, String> descriptions) {}

  @Override
  public @NotNull String name() {
    return "Fabric";
  }

  @Override
  public @NotNull String version() {
    return TaerraFabric.version();
  }

  @Override
  public @NotNull Task repeat(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    final @NotNull TickTask repeated = new TickTask(task, delayTicks, periodTicks);
    this.tasks.add(repeated);
    return () -> this.tasks.remove(repeated);
  }

  @Override
  public @NotNull Task repeatAsync(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    final @NotNull ScheduledFuture<?> repeated =
        this.timer.scheduleWithFixedDelay(
            () -> {
              try {
                task.run();
              } catch (final RuntimeException e) {
                logger().log(Level.WARNING, "A task failed: " + Throwables.describe(e), e);
              }
            },
            delayTicks * TICK_MILLIS,
            periodTicks * TICK_MILLIS,
            TimeUnit.MILLISECONDS);
    return () -> repeated.cancel(false);
  }

  @Override
  public boolean has(final @NotNull ServerPlayer player, final @NotNull String permission) {
    return FabricPermissions.has(this.server, player, permission);
  }

  @Override
  public boolean vanished(final @NotNull ServerPlayer player) {
    return VANISH && VanishAPI.isVanished(player);
  }

  @Override
  public boolean hasMod(final @NotNull ServerPlayer player) {
    return ServerPlayNetworking.canSend(player, HandshakePayload.TYPE);
  }

  @Override
  public void sendToMod(final @NotNull ServerPlayer player, final byte @NotNull [] message) {
    if (hasMod(player)) {
      ServerPlayNetworking.send(
          player, new HandshakePayload(new String(message, StandardCharsets.UTF_8)));
    }
  }

  @Override
  public @NotNull Audience audience(final @Nullable UUID player) {
    final @Nullable ServerPlayer online =
        player == null ? null : this.server.getPlayerList().getPlayer(player);
    return online == null ? Audience.empty() : FabricChat.of(online);
  }

  @Override
  public @NotNull CompletableFuture<Boolean> teleport(
      final @NotNull ServerPlayer player,
      final @NotNull ServerLevel level,
      final @NotNull Vec3 to) {
    return CompletableFuture.completedFuture(
        player.teleportTo(
            level, to.x(), to.y(), to.z(), Set.of(), player.getYRot(), player.getXRot(), true));
  }

  @Override
  public @NotNull String environment(final @NotNull ServerLevel level) {
    final @NotNull Holder<DimensionType> type = level.dimensionTypeRegistration();
    if (type.is(BuiltinDimensionTypes.NETHER)) {
      return "NETHER";
    }
    if (type.is(BuiltinDimensionTypes.END)) {
      return "THE_END";
    }
    return type.is(BuiltinDimensionTypes.OVERWORLD) ? "NORMAL" : "CUSTOM";
  }

  @Override
  public @NotNull ChunkLoads chunkLoads(final @NotNull ServerLevel level) {
    final @NotNull Map<Long, FullChunkStatus> chunks = new HashMap<>();
    for (final @NotNull ChunkHolder holder :
        level.getChunkSource().chunkMap.visibleChunkMap.values()) {
      final @NotNull ChunkPos position = holder.getPos();
      final @Nullable LevelChunk loaded =
          level.getChunkSource().getChunkNow(position.x(), position.z());
      if (loaded != null) {
        chunks.put(ChunkCoordinate.key(position.x(), position.z()), loaded.getFullStatus());
      }
    }
    return new ChunkLoads(
        chunks,
        Map.of(),
        this.server.getPlayerList().getViewDistance(),
        this.server.getPlayerList().getSimulationDistance());
  }

  @Override
  public @NotNull Sender sender(final @NotNull CommandSourceStack source) {
    final @Nullable ServerPlayer player = player(source.source);
    return player == null
        ? new Sender(
            new FabricChat(source.source::sendSystemMessage, Locale.US),
            source.getTextName(),
            null,
            node -> FabricPermissions.has(this.server, source, node))
        : new Sender(
            FabricChat.of(player),
            player.getGameProfile().name(),
            player,
            node -> has(player, node));
  }

  private @Nullable ServerPlayer player(final @NotNull CommandSource source) {
    for (final @NotNull ServerPlayer player : this.server.getPlayerList().getPlayers()) {
      if (player.commandSource() == source) {
        return player;
      }
    }
    return null;
  }

  private static final class TickTask {

    private final @NotNull Runnable task;
    private final long period;
    private long remaining;

    private TickTask(final @NotNull Runnable task, final long delay, final long period) {
      super();
      this.task = task;
      this.period = period;
      this.remaining = delay;
    }

    private boolean due() {
      return this.remaining-- <= 0L;
    }

    private boolean once() {
      return this.period <= 0L;
    }

    private void run() {
      this.remaining = this.period - 1L;
      this.task.run();
    }
  }
}
