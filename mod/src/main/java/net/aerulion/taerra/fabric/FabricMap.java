package net.aerulion.taerra.fabric;

import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import net.aerulion.taerra.bootstrap.MapServer;
import net.aerulion.taerra.chat.MapHint;
import net.aerulion.taerra.config.LiveSettings;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.player.PlayerMapPayloadSerializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record FabricMap(
    @NotNull FabricPlatform platform,
    @NotNull MapServer map,
    @NotNull BlockChanges changes,
    @NotNull MapHint hint) {

  static @NotNull FabricMap start(final @NotNull FabricPlatform platform) throws IOException {
    final @NotNull TaerraConfig config = TaerraConfig.load(platform);
    final @NotNull MinecraftServer server = platform.server();
    final @NotNull MapServer map =
        new MapServer(
            config,
            new MapLayers(),
            new MapServer.Host(
                "Fabric " + server.getServerVersion(),
                () -> "",
                new NoIntegrations(),
                player -> !PlayerMapPayloadSerializer.shouldIncludePlayer(platform, player),
                _ -> false,
                FabricLoader.getInstance().getGameDir().toFile(),
                name -> worldId(server, name)));
    try {
      map.start();
      FirstRenders.start(platform, map.renders());
      if (platform.fresh()) {
        server
            .getAllLevels()
            .forEach(level ->
                platform
                    .chunkLoads(level)
                    .chunks()
                    .keySet()
                    .forEach(chunk ->
                        map.worldChanges()
                            .chunkGenerated(
                                level, ChunkCoordinate.keyX(chunk), ChunkCoordinate.keyZ(chunk))));
      }
    } catch (final RuntimeException e) {
      map.stop();
      throw e;
    }
    return new FabricMap(
        platform,
        map,
        new BlockChanges(map.worldChanges()),
        new MapHint(config, map.webSettings()));
  }

  private static @Nullable String worldId(
      final @NotNull MinecraftServer server, final @NotNull String name) {
    final @Nullable ServerLevel level =
        name.equals(server.getWorldData().getLevelName())
            ? server.overworld()
            : WorldKeys.resolve(server, name);
    return level == null ? null : WorldKeys.id(level);
  }

  void stop() {
    this.changes.flush();
    this.map.stop();
    this.platform.close();
  }

  void tick() {
    this.changes.flush();
    this.platform.tick();
  }

  void addCommands() {
    FabricCommands.add(this.platform.server(), this.map.commands().keySet());
  }

  void register(final @NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
    FabricCommands.register(this.platform.server(), dispatcher, this.map.commands().keySet());
  }

  void greet(final @NotNull ServerPlayer player) {
    if (this.platform.reaches(player, this.map.webSettings().host())) {
      this.map.handshake().greet(player);
    }
  }

  void joined(final @NotNull ServerPlayer player, final @NotNull AttachmentType<Long> hinted) {
    if (this.platform.hasMod(player)) {
      greet(player);
    }
    if (this.platform.singleplayer()) {
      return;
    }
    this.platform.later(
        () -> {
          if (!player.hasDisconnected()
              && this.hint.show(player, player.getAttachedOrElse(hinted, 0L))) {
            player.setAttached(hinted, System.currentTimeMillis());
          }
        },
        MapHint.DELAY_TICKS);
  }

  private record NoIntegrations() implements LiveSettings.Integrations {

    @Override
    public Platform.@Nullable Task start(
        final LiveSettings.@NotNull Layer layer, final boolean shown) {
      return null;
    }

    @Override
    public @NotNull Collection<MapMarker> borders() {
      return List.of();
    }
  }
}
