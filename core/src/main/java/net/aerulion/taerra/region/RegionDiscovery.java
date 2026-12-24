package net.aerulion.taerra.region;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.aerulion.taerra.api.event.region.RegionDiscoverEvent;
import net.aerulion.taerra.chat.Messages;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.event.EventsImpl;
import net.aerulion.taerra.model.WorldKeys;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.auth.ModHandshake;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class RegionDiscovery {

  private static final long INTERVAL_TICKS = 10L;

  private final @NotNull Platform platform;
  private final @NotNull EventsImpl events;
  private final @NotNull TaerraConfig config;
  private final @NotNull MapRegions regions;
  private final @NotNull RegionDiscoveries discoveries;
  private final @NotNull ModHandshake mods;
  private final @NotNull BiConsumer<UUID, String> discovered;

  public RegionDiscovery(
      final @NotNull Platform platform,
      final @NotNull EventsImpl events,
      final @NotNull TaerraConfig config,
      final @NotNull MapRegions regions,
      final @NotNull RegionDiscoveries discoveries,
      final @NotNull ModHandshake mods,
      final @NotNull BiConsumer<UUID, String> discovered) {
    super();
    this.platform = platform;
    this.events = events;
    this.config = config;
    this.regions = regions;
    this.discoveries = discoveries;
    this.mods = mods;
    this.discovered = discovered;
  }

  public void start() {
    this.platform.repeat(
        () -> {
          final @NotNull Map<UUID, MapRegion> visits = new HashMap<>();
          for (final @NotNull ServerPlayer player :
              this.platform.server().getPlayerList().getPlayers()) {
            final @NotNull String world = WorldKeys.id(player.level());
            if (!this.config.worldVisible(world, node -> this.platform.has(player, node))) {
              continue;
            }
            final @Nullable MapRegion region =
                this.regions.at(world, player.getBlockX() >> 4, player.getBlockZ() >> 4);
            if (region != null && region.discoverable()) {
              visits.put(player.getUUID(), region);
            }
          }
          if (!visits.isEmpty()) {
            this.platform.runAsync(
                () -> visits.forEach((uuid, region) -> discover(uuid, region, true)));
          }
        },
        INTERVAL_TICKS,
        INTERVAL_TICKS);
  }

  public boolean discover(
      final @NotNull UUID uuid, final @NotNull MapRegion region, final boolean entered) {
    if (!this.discoveries.discover(uuid, region)) {
      return false;
    }
    this.platform.runSync(() -> {
      final @Nullable ServerPlayer player = this.platform.server().getPlayerList().getPlayer(uuid);
      if (player != null && !region.name().isEmpty()) {
        player.connection.send(
            new ClientboundSoundEntityPacket(
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.UI,
                player,
                1.0f,
                1.0f,
                player.getRandom().nextLong()));
        if (!this.mods.discovered(player, region.name())) {
          this.platform.audience(uuid).sendMessage(Messages.discovered(region.name()));
        }
      }
      this.discovered.accept(uuid, region.name());
      if (player != null) {
        this.events.fire(
            new RegionDiscoverEvent(
                uuid,
                new RegionImpl(region),
                entered ? RegionDiscoverEvent.Cause.ENTERED : RegionDiscoverEvent.Cause.PLUGIN));
      }
    });
    return true;
  }
}
