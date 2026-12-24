package net.aerulion.taerra.platform;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.aerulion.taerra.api.event.web.WebTeleportEvent;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.aerulion.taerra.yaml.YamlFile;
import net.kyori.adventure.audience.Audience;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PaperPlatform implements Platform {

  private static final @NotNull String CONFIG = "config.yml";

  private final @NotNull Plugin plugin;
  private final @NotNull File configFile;
  private final @NotNull YamlFile config;
  private final @NotNull MapEvents events;

  public PaperPlatform(final @NotNull Plugin plugin) {
    super();
    this.plugin = plugin;
    this.configFile = new File(plugin.getDataFolder(), CONFIG);
    this.config = YamlFile.load(this.configFile, shippedConfig(plugin));
    this.events = new PaperEvents(plugin);
  }

  private static @NotNull String shippedConfig(final @NotNull Plugin plugin) {
    try (final @Nullable InputStream input = plugin.getResource(CONFIG)) {
      if (input == null) {
        throw new IllegalStateException(CONFIG + " is missing from the plugin jar");
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public @NotNull Logger logger() {
    return this.plugin.getLogger();
  }

  @Override
  public @NotNull File dataFolder() {
    return this.plugin.getDataFolder();
  }

  @Override
  public @NotNull YamlFile config() {
    return this.config;
  }

  @Override
  public void saveConfig() {
    try {
      this.config.save(this.configFile);
    } catch (final IOException e) {
      logger().log(Level.SEVERE, "Failed to save " + CONFIG, e);
    }
  }

  @Override
  public @NotNull MinecraftServer server() {
    return MinecraftServer.getServer();
  }

  @Override
  public @NotNull MapEvents events() {
    return this.events;
  }

  @Override
  public void runSync(final @NotNull Runnable task) {
    this.plugin.getServer().getScheduler().runTask(this.plugin, task);
  }

  @Override
  public void runAsync(final @NotNull Runnable task) {
    this.plugin.getServer().getScheduler().runTaskAsynchronously(this.plugin, task);
  }

  @Override
  public @NotNull CompletableFuture<?> loadChunk(
      final @NotNull ServerLevel level, final int chunkX, final int chunkZ) {
    return level.getWorld().getChunkAtAsync(chunkX, chunkZ);
  }

  @Override
  public <T> @NotNull Future<T> callSync(final @NotNull Callable<T> task) {
    return this.plugin.getServer().getScheduler().callSyncMethod(this.plugin, task);
  }

  @Override
  public void registerWebPermissions(final @NotNull Map<String, String> descriptions) {
    final @NotNull PluginManager manager = this.plugin.getServer().getPluginManager();
    for (final @NotNull Permission permission : List.copyOf(manager.getPermissions())) {
      if (TaerraConfig.webPermission(permission.getName())
          && !descriptions.containsKey(permission.getName())) {
        manager.removePermission(permission);
      }
    }
    descriptions.forEach((node, description) -> {
      if (manager.getPermission(node) == null) {
        manager.addPermission(new Permission(node, description, PermissionDefault.OP));
      }
    });
  }

  @Override
  public @NotNull String version() {
    return this.plugin.getPluginMeta().getVersion();
  }

  @Override
  public @NotNull Task repeat(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    return this.plugin
            .getServer()
            .getScheduler()
            .runTaskTimer(this.plugin, task, delayTicks, periodTicks)
        ::cancel;
  }

  @Override
  public @NotNull Task repeatAsync(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    return this.plugin
            .getServer()
            .getScheduler()
            .runTaskTimerAsynchronously(this.plugin, task, delayTicks, periodTicks)
        ::cancel;
  }

  @Override
  public boolean has(final @NotNull ServerPlayer player, final @NotNull String permission) {
    return player.getBukkitEntity().hasPermission(permission);
  }

  @Override
  @SuppressWarnings("deprecation")
  public boolean vanished(final @NotNull ServerPlayer player) {
    return player.getBukkitEntity().getMetadata("vanished").stream()
        .anyMatch(MetadataValue::asBoolean);
  }

  @Override
  public boolean hasMod(final @NotNull ServerPlayer player) {
    return player.getBukkitEntity().getListeningPluginChannels().contains(ModHandshake.CHANNEL);
  }

  @Override
  public void sendToMod(final @NotNull ServerPlayer player, final byte @NotNull [] message) {
    player.getBukkitEntity().sendPluginMessage(this.plugin, ModHandshake.CHANNEL, message);
  }

  @Override
  public @NotNull Audience audience(final @Nullable UUID player) {
    final @Nullable Player online =
        player == null ? null : this.plugin.getServer().getPlayer(player);
    return online == null ? Audience.empty() : online;
  }

  @Override
  public @NotNull CompletableFuture<Boolean> teleport(
      final @NotNull ServerPlayer player,
      final @NotNull ServerLevel level,
      final @NotNull Vec3 to) {
    final @NotNull Player teleported = player.getBukkitEntity();
    final @NotNull Location target =
        new Location(
            level.getWorld(), to.x(), to.y(), to.z(), teleported.getYaw(), teleported.getPitch());
    final @NotNull WebTeleportEvent event = new WebTeleportEvent(teleported, target);
    this.plugin.getServer().getPluginManager().callEvent(event);
    return event.isCancelled()
        ? CompletableFuture.completedFuture(false)
        : teleported.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
  }

  @Override
  public @NotNull String environment(final @NotNull ServerLevel level) {
    return level.getWorld().getEnvironment().name();
  }

  @Override
  public @NotNull ChunkLoads chunkLoads(final @NotNull ServerLevel level) {
    final @NotNull World world = level.getWorld();
    final @NotNull Map<Long, FullChunkStatus> chunks = new HashMap<>();
    for (final @NotNull Chunk chunk : world.getLoadedChunks()) {
      final @Nullable LevelChunk loaded = level.getChunkIfLoaded(chunk.getX(), chunk.getZ());
      if (loaded != null) {
        chunks.put(ChunkCoordinate.key(chunk.getX(), chunk.getZ()), loaded.getFullStatus());
      }
    }
    final @NotNull Map<Long, Set<String>> tickets = new HashMap<>();
    world
        .getPluginChunkTickets()
        .forEach((owner, held) -> {
          for (final @NotNull Chunk chunk : held) {
            tickets
                .computeIfAbsent(
                    ChunkCoordinate.key(chunk.getX(), chunk.getZ()), _ -> new TreeSet<>())
                .add(owner.getName());
          }
        });
    return new ChunkLoads(chunks, tickets, world.getViewDistance(), world.getSimulationDistance());
  }

  @Override
  public @NotNull Sender sender(final @NotNull CommandSourceStack source) {
    final @NotNull CommandSender sender = source.getSender();
    return new Sender(
        sender,
        sender.getName(),
        sender instanceof final @NotNull Player player ? PaperWorlds.player(player) : null,
        sender::hasPermission);
  }
}
