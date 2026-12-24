package net.aerulion.taerra.platform;

import java.io.File;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.function.Predicate;
import java.util.logging.Logger;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.yaml.YamlFile;
import net.kyori.adventure.audience.Audience;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface Platform {

  @NotNull
  Logger logger();

  @NotNull
  File dataFolder();

  @NotNull
  YamlFile config();

  void saveConfig();

  default boolean singleplayer() {
    return false;
  }

  default int webPort(final int configured) {
    return configured;
  }

  @NotNull
  MinecraftServer server();

  default boolean onMainThread() {
    return server().isSameThread();
  }

  boolean installed(@NotNull String owner);

  default @NotNull String owner(final @NotNull String name) {
    final @NotNull String owner = name.toLowerCase(Locale.ROOT);
    if (!installed(owner)) {
      throw new IllegalArgumentException("No plugin or mod " + name + " is installed");
    }
    return owner;
  }

  <T> @NotNull Future<T> callSync(@NotNull Callable<T> task);

  void runSync(@NotNull Runnable task);

  void runAsync(@NotNull Runnable task);

  @NotNull
  CompletableFuture<?> loadChunk(@NotNull ServerLevel level, int chunkX, int chunkZ);

  default @Nullable ChunkHolder chunkHolder(
      final @NotNull ServerLevel level, final int chunkX, final int chunkZ) {
    return level.getChunkSource().chunkMap.getUpdatingChunkIfPresent(ChunkPos.pack(chunkX, chunkZ));
  }

  void registerWebPermissions(@NotNull Map<String, String> descriptions);

  @NotNull
  String version();

  @NotNull
  String name();

  @NotNull
  Task repeat(@NotNull Runnable task, long delayTicks, long periodTicks);

  @NotNull
  Task repeatAsync(@NotNull Runnable task, long delayTicks, long periodTicks);

  boolean has(@NotNull ServerPlayer player, @NotNull String permission);

  boolean vanished(@NotNull ServerPlayer player);

  boolean hasMod(@NotNull ServerPlayer player);

  default boolean reaches(final @NotNull ServerPlayer player, final @NotNull String host) {
    return true;
  }

  void sendToMod(@NotNull ServerPlayer player, byte @NotNull [] message);

  @NotNull
  Audience audience(@Nullable UUID player);

  @NotNull
  CompletableFuture<Boolean> teleport(
      @NotNull ServerPlayer player, @NotNull ServerLevel level, @NotNull Vec3 to);

  @NotNull
  String environment(@NotNull ServerLevel level);

  @NotNull
  ChunkLoads chunkLoads(@NotNull ServerLevel level);

  @NotNull
  Sender sender(@NotNull CommandSourceStack source);

  record Sender(
      @NotNull Audience audience,
      @NotNull String name,
      @Nullable ServerPlayer player,
      @NotNull Predicate<String> permissions) {

    public boolean has(final @NotNull TaerraPermission permission) {
      return this.permissions.test(permission.node());
    }
  }

  interface Task {

    void cancel();
  }
}
