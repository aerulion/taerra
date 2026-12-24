package net.aerulion.taerra.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.sk89q.worldedit.fabric.FabricAdapter;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import net.aerulion.taerra.bootstrap.MapServer;
import net.aerulion.taerra.chat.MapHint;
import net.aerulion.taerra.config.LiveSettings;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.integration.ChunkyBorders;
import net.aerulion.taerra.integration.ChunkyGeneration;
import net.aerulion.taerra.integration.LuckPermsGrants;
import net.aerulion.taerra.integration.WorldEditChanges;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MapMarker;
import net.aerulion.taerra.model.ChunkCoordinate;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.player.PlayerMapPayloadSerializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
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
    @NotNull MapHint hint,
    Platform.@Nullable Task worldEdit) {

  private static final @NotNull List<String> INTEGRATIONS =
      List.of("chunky", "chunkyborder", "luckperms", "vanish", "worldedit");

  static @NotNull FabricMap start(final @NotNull FabricPlatform platform) throws IOException {
    final @NotNull TaerraConfig config = TaerraConfig.load(platform);
    final @NotNull MinecraftServer server = platform.server();
    final @NotNull MapServer map =
        new MapServer(
            config,
            new MapLayers(),
            new MapServer.Host(
                "Fabric " + server.getServerVersion(),
                FabricMap::integrations,
                new Integrations(server),
                player -> !PlayerMapPayloadSerializer.shouldIncludePlayer(platform, player),
                loaded("chunky") ? ChunkyGeneration.start(platform, WorldKeys::id) : _ -> false,
                FabricLoader.getInstance().getGameDir().toFile(),
                name -> worldId(server, name)));
    try {
      map.start();
      FirstRenders.start(platform, map.renders());
      if (loaded("luckperms") && !platform.singleplayer()) {
        LuckPermsGrants.start(
            FabricLoader.getInstance().getModContainer(TaerraFabric.MOD_ID).orElseThrow(),
            config,
            map.sessions(),
            uuid -> FabricPermissions.operator(server, uuid));
      }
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
        new MapHint(config, map.webSettings()),
        loaded("worldedit")
            ? WorldEditChanges.start(
                platform, map.worldChanges(), FabricAdapter.get()::toNativeWorld)
            : null);
  }

  private static boolean loaded(final @NotNull String mod) {
    return FabricLoader.getInstance().isModLoaded(mod);
  }

  private static @NotNull String integrations() {
    return INTEGRATIONS.stream()
        .flatMap(id -> FabricLoader.getInstance().getModContainer(id).stream())
        .map(ModContainer::getMetadata)
        .map(mod -> mod.getName() + " " + mod.getVersion().getFriendlyString())
        .collect(Collectors.joining(", "));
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
    if (this.worldEdit != null) {
      this.worldEdit.cancel();
    }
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

  private record Integrations(@NotNull MinecraftServer server)
      implements LiveSettings.Integrations {

    @Override
    public Platform.@Nullable Task start(
        final LiveSettings.@NotNull Layer layer, final boolean shown) {
      return null;
    }

    @Override
    public @NotNull Collection<MapMarker> borders() {
      return loaded("chunkyborder")
          ? ChunkyBorders.borders(name -> WorldKeys.resolve(this.server, name))
          : List.of();
    }
  }
}
