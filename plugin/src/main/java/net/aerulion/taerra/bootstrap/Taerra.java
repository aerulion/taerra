package net.aerulion.taerra.bootstrap;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.stream.Collectors;
import net.aerulion.taerra.api.TaerraApi;
import net.aerulion.taerra.chat.MapHint;
import net.aerulion.taerra.command.PaperCommands;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.icon.MarkerIconsImpl;
import net.aerulion.taerra.integration.ChunkyGeneration;
import net.aerulion.taerra.integration.LuckPermsGrants;
import net.aerulion.taerra.integration.MarkerIntegrations;
import net.aerulion.taerra.integration.WorldEditChanges;
import net.aerulion.taerra.listener.DeathListener;
import net.aerulion.taerra.listener.JoinHint;
import net.aerulion.taerra.listener.ModChannel;
import net.aerulion.taerra.listener.world.WorldChangeListener;
import net.aerulion.taerra.marker.MapLayers;
import net.aerulion.taerra.marker.MarkerRegistryImpl;
import net.aerulion.taerra.permission.PaperPermissions;
import net.aerulion.taerra.platform.PaperPlatform;
import net.aerulion.taerra.platform.PaperWorlds;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.player.NavigationImpl;
import net.aerulion.taerra.region.RegionsImpl;
import net.aerulion.taerra.util.Throwables;
import net.aerulion.taerra.waypoint.WaypointsApiImpl;
import net.aerulion.taerra.web.player.MapPlayersImpl;
import net.aerulion.taerra.web.player.PlayerMapPayloadSerializer;
import net.minecraft.server.level.ServerLevel;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Taerra extends JavaPlugin {

  private static final @NotNull List<String> INTEGRATIONS =
      List.of(
          "WorldEdit",
          "WorldGuard",
          "LuckPerms",
          "Chunky",
          "ChunkyBorder",
          "Towny",
          "GriefPrevention",
          "PlotSquared");

  private @Nullable MapServer map;

  static @NotNull String trimVersion(final @NotNull String version) {
    return version.replaceFirst("[ -].*$", "").replaceFirst("(\\.0)+$", "");
  }

  @Override
  public void onDisable() {
    final @Nullable MapServer map = this.map;
    if (map != null) {
      map.stop();
    }
  }

  @Override
  public void onEnable() {
    final @Nullable String builtFor = getPluginMeta().getAPIVersion();
    if (builtFor == null
        || !trimVersion(getServer().getMinecraftVersion()).equals(trimVersion(builtFor))) {
      getLogger()
          .severe(
              "This build is for Minecraft "
                  + builtFor
                  + " but the server runs "
                  + getServer().getMinecraftVersion()
                  + ", download the matching TAERRA build");
      getServer().getPluginManager().disablePlugin(this);
      return;
    }

    final long startTime = System.currentTimeMillis();

    try {
      final @NotNull PluginManager plugins = getServer().getPluginManager();
      final @NotNull Platform platform = new PaperPlatform(this);
      final @NotNull TaerraConfig config = TaerraConfig.load(platform);
      PaperPermissions.register(this);
      config.registerPermissions();

      final @NotNull MapLayers layers = new MapLayers();
      final @NotNull MarkerRegistryImpl markers = new MarkerRegistryImpl(this, layers);
      final @NotNull MapPlayersImpl mapPlayers =
          new MapPlayersImpl(player ->
              !PlayerMapPayloadSerializer.shouldIncludePlayer(
                  platform, PaperWorlds.player(player)));
      final @NotNull Predicate<ServerLevel> generating =
          plugins.isPluginEnabled("Chunky")
              ? ChunkyGeneration.start(platform, level -> level.getWorld().getName())
              : _ -> false;

      final @NotNull MapServer map =
          new MapServer(
              config,
              layers,
              new MapServer.Host(
                  getServer().getName() + " " + getServer().getVersion(),
                  this::integrations,
                  new MarkerIntegrations(this, markers, config),
                  player -> mapPlayers.hidden(player.getBukkitEntity()),
                  generating,
                  getDataFolder().getParentFile(),
                  this::worldId));
      this.map = map;
      map.start();

      if (plugins.isPluginEnabled("LuckPerms")) {
        LuckPermsGrants.start(
            this, config, map.sessions(), uuid -> getServer().getOfflinePlayer(uuid).isOp());
      }
      if (plugins.isPluginEnabled("WorldEdit")) {
        WorldEditChanges.start(
            platform, map.worldChanges(), world -> PaperWorlds.level(BukkitAdapter.adapt(world)));
      }
      final @NotNull MarkerIconsImpl icons = new MarkerIconsImpl(this, map.icons());
      new ModChannel(platform, map.handshake()).start(this);
      plugins.registerEvents(new JoinHint(this, new MapHint(config, map.webSettings())), this);
      plugins.registerEvents(markers, this);
      plugins.registerEvents(icons, this);
      plugins.registerEvents(mapPlayers, this);
      plugins.registerEvents(new DeathListener(map), this);
      plugins.registerEvents(new WorldChangeListener(map.worldChanges()), this);
      getServer()
          .getServicesManager()
          .register(
              TaerraApi.class,
              new TaerraApiImpl(
                  this,
                  markers,
                  icons,
                  new RegionsImpl(
                      map.regions(),
                      map.discoveries(),
                      (uuid, region) -> map.regionDiscovery().discover(uuid, region, false)),
                  new WaypointsApiImpl(this, map.waypoints(), map.personalWaypoints()),
                  new NavigationImpl(map.preferences()),
                  mapPlayers,
                  map.webSettings(),
                  map.worldChanges()),
              this,
              ServicePriority.Normal);
      PaperCommands.register(this, map.commands());

      final long duration = System.currentTimeMillis() - startTime;
      getLogger().info("Enabled in " + duration + "ms");
    } catch (final Exception e) {
      getLogger().log(Level.SEVERE, "Failed to enable: " + Throwables.describe(e), e);
      getServer().getPluginManager().disablePlugin(this);
    }
  }

  private @Nullable String worldId(final @NotNull String name) {
    final @Nullable World world = getServer().getWorld(name);
    return world == null ? null : PaperWorlds.id(world);
  }

  private @NotNull String integrations() {
    return INTEGRATIONS.stream()
        .map(getServer().getPluginManager()::getPlugin)
        .filter(Objects::nonNull)
        .filter(Plugin::isEnabled)
        .map(found -> found.getName() + " " + found.getPluginMeta().getVersion())
        .collect(Collectors.joining(", "));
  }
}
