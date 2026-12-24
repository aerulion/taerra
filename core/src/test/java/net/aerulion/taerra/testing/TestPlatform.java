package net.aerulion.taerra.testing;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.logging.Logger;
import net.aerulion.taerra.platform.ChunkLoads;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.yaml.YamlFile;
import net.kyori.adventure.audience.Audience;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class TestPlatform implements Platform {

  public static final @NotNull String MISSING = "missing";

  private final @NotNull File dataFolder;
  private final @NotNull YamlFile config = new YamlFile();
  private final @NotNull Map<String, String> webPermissions = new HashMap<>();

  public TestPlatform(final @NotNull File dataFolder) {
    super();
    this.dataFolder = dataFolder;
  }

  public @NotNull Map<String, String> webPermissions() {
    return this.webPermissions;
  }

  @Override
  public @NotNull Logger logger() {
    return Logger.getLogger("test");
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
  public void saveConfig() {}

  @Override
  public @NotNull MinecraftServer server() {
    throw new UnsupportedOperationException();
  }

  @Override
  public boolean onMainThread() {
    return true;
  }

  @Override
  public boolean installed(final @NotNull String owner) {
    return !owner.equals(MISSING);
  }

  @Override
  public void runSync(final @NotNull Runnable task) {
    task.run();
  }

  @Override
  public void runAsync(final @NotNull Runnable task) {
    task.run();
  }

  @Override
  public @NotNull CompletableFuture<?> loadChunk(
      final @NotNull ServerLevel level, final int chunkX, final int chunkZ) {
    return CompletableFuture.completedFuture(null);
  }

  @Override
  public <T> @NotNull Future<T> callSync(final @NotNull Callable<T> task) {
    final @NotNull FutureTask<T> future = new FutureTask<>(task);
    future.run();
    return future;
  }

  @Override
  public void registerWebPermissions(final @NotNull Map<String, String> descriptions) {
    this.webPermissions.clear();
    this.webPermissions.putAll(descriptions);
  }

  @Override
  public @NotNull String name() {
    return "Test";
  }

  @Override
  public @NotNull String version() {
    return "test";
  }

  @Override
  public @NotNull Task repeat(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    return () -> {};
  }

  @Override
  public @NotNull Task repeatAsync(
      final @NotNull Runnable task, final long delayTicks, final long periodTicks) {
    return () -> {};
  }

  @Override
  public boolean has(final @NotNull ServerPlayer player, final @NotNull String permission) {
    throw new UnsupportedOperationException();
  }

  @Override
  public boolean vanished(final @NotNull ServerPlayer player) {
    throw new UnsupportedOperationException();
  }

  @Override
  public boolean hasMod(final @NotNull ServerPlayer player) {
    throw new UnsupportedOperationException();
  }

  @Override
  public void sendToMod(final @NotNull ServerPlayer player, final byte @NotNull [] message) {
    throw new UnsupportedOperationException();
  }

  @Override
  public @NotNull Audience audience(final @Nullable UUID player) {
    return Audience.empty();
  }

  @Override
  public @NotNull CompletableFuture<Boolean> teleport(
      final @NotNull ServerPlayer player,
      final @NotNull ServerLevel level,
      final @NotNull Vec3 to) {
    throw new UnsupportedOperationException();
  }

  @Override
  public @NotNull String environment(final @NotNull ServerLevel level) {
    throw new UnsupportedOperationException();
  }

  @Override
  public @NotNull ChunkLoads chunkLoads(final @NotNull ServerLevel level) {
    throw new UnsupportedOperationException();
  }

  @Override
  public @NotNull Sender sender(final @NotNull CommandSourceStack source) {
    throw new UnsupportedOperationException();
  }
}
