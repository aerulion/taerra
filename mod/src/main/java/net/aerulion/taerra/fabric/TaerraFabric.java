package net.aerulion.taerra.fabric;

import com.mojang.serialization.Codec;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.aerulion.taerra.mod.session.HandshakePayload;
import net.aerulion.taerra.util.Throwables;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class TaerraFabric implements ModInitializer {

  public static final @NotNull String MOD_ID = "taerra";

  private static volatile @Nullable FabricMap session;

  public static @NotNull String version() {
    return FabricLoader.getInstance()
        .getModContainer(MOD_ID)
        .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
        .orElse("unknown");
  }

  public static void blockChanged(
      final @NotNull ServerLevel level,
      final @NotNull BlockPos position,
      final @NotNull BlockState before,
      final @NotNull BlockState after) {
    final @Nullable FabricMap session = TaerraFabric.session;
    if (session != null && before.getBlock() != after.getBlock()) {
      session.changes().changed(level, position);
    }
  }

  public static void biomesChanged(
      final @NotNull ServerLevel level, final @NotNull ChunkPos chunk) {
    final @Nullable FabricMap session = TaerraFabric.session;
    if (session != null) {
      session
          .changes()
          .changes()
          .boxChanged(
              level,
              chunk.getWorldPosition().atY(level.getMinY()),
              new BlockPos(chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ()));
    }
  }

  public static void ticked() {
    with(FabricMap::tick);
  }

  private static void with(final @NotNull Consumer<FabricMap> action) {
    final @Nullable FabricMap session = TaerraFabric.session;
    if (session != null) {
      action.accept(session);
    }
  }

  private static void start(final @NotNull MinecraftServer server) {
    final long startedAt = System.currentTimeMillis();
    final @NotNull FabricPlatform platform = new FabricPlatform(server);
    try {
      final @NotNull FabricMap started = FabricMap.start(platform);
      session = started;
      started.addCommands();
      platform.logger().info("Enabled in " + (System.currentTimeMillis() - startedAt) + "ms");
    } catch (final Exception | LinkageError e) {
      platform.logger().log(Level.SEVERE, "Failed to enable: " + Throwables.describe(e), e);
      platform.close();
    }
  }

  private static void stop() {
    final @Nullable FabricMap stopped = session;
    session = null;
    if (stopped != null) {
      stopped.stop();
    }
  }

  @Override
  public void onInitialize() {
    final @NotNull AttachmentType<Long> hinted =
        AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(MOD_ID, "join_hint"),
            hint -> hint.persistent(Codec.LONG).copyOnDeath());
    PayloadTypeRegistry.clientboundPlay().register(HandshakePayload.TYPE, HandshakePayload.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(HandshakePayload.TYPE, HandshakePayload.CODEC);
    final @NotNull Identifier afterOtherMods = Identifier.fromNamespaceAndPath(MOD_ID, "late");
    ServerLifecycleEvents.SERVER_STARTED.addPhaseOrdering(Event.DEFAULT_PHASE, afterOtherMods);
    ServerLifecycleEvents.SERVER_STARTED.register(afterOtherMods, TaerraFabric::start);
    ServerLifecycleEvents.SERVER_STOPPING.register(_ -> stop());
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, _, _) -> with(session -> session.register(dispatcher)));
    ServerPlayNetworking.registerGlobalReceiver(
        HandshakePayload.TYPE,
        (payload, context) ->
            with(session ->
                session
                    .map()
                    .handshake()
                    .answered(
                        context.player().getUUID(),
                        payload.json().getBytes(StandardCharsets.UTF_8))));
    ClientboundPlayChannelEvents.REGISTER.register((handler, _, server, channels) -> {
      if (channels.contains(HandshakePayload.TYPE.id())
          && server.getPlayerList().getPlayer(handler.player.getUUID()) == handler.player) {
        with(session -> session.map().handshake().greet(handler.player));
      }
    });
    ServerPlayConnectionEvents.JOIN.register(
        (handler, _, _) -> with(session -> session.joined(handler.player, hinted)));
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, _) -> with(session -> session.map().handshake().left(handler.player.getUUID())));
    ServerLivingEntityEvents.AFTER_DEATH.register((entity, _) -> {
      if (entity instanceof final @NotNull ServerPlayer player) {
        with(session -> session.map().died(player));
      }
    });
    ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
      if (generated) {
        with(session ->
            session
                .map()
                .worldChanges()
                .chunkGenerated(level, chunk.getPos().x(), chunk.getPos().z()));
      }
    });
  }
}
