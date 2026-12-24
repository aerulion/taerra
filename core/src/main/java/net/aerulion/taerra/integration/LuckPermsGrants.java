package net.aerulion.taerra.integration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.permission.TaerraPermission;
import net.aerulion.taerra.platform.Platform;
import net.aerulion.taerra.web.auth.WebGrants;
import net.aerulion.taerra.web.auth.WebSessions;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.event.EventBus;
import net.luckperms.api.event.node.NodeMutateEvent;
import net.luckperms.api.event.sync.PostNetworkSyncEvent;
import net.luckperms.api.event.sync.PostSyncEvent;
import net.luckperms.api.event.sync.SyncType;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.OptionKey;
import net.luckperms.api.util.Tristate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LuckPermsGrants {

  private static final long REFRESH_TICKS = 20L;
  private static final @NotNull OptionKey<Boolean> OP = OptionKey.of("op", Boolean.class);

  private final @NotNull Platform platform;
  private final @NotNull TaerraConfig config;
  private final @NotNull WebSessions sessions;
  private final @NotNull LuckPerms luckPerms;
  private final @NotNull Predicate<UUID> operator;
  private final @NotNull Set<UUID> changed = ConcurrentHashMap.newKeySet();
  private final @NotNull Queue<User> loaded = new ConcurrentLinkedQueue<>();
  private final @NotNull AtomicBoolean everyone = new AtomicBoolean(true);

  private LuckPermsGrants(
      final @NotNull TaerraConfig config,
      final @NotNull WebSessions sessions,
      final @NotNull LuckPerms luckPerms,
      final @NotNull Predicate<UUID> operator) {
    super();
    this.platform = config.platform();
    this.config = config;
    this.sessions = sessions;
    this.luckPerms = luckPerms;
    this.operator = operator;
  }

  public static void start(
      final @NotNull Object plugin,
      final @NotNull TaerraConfig config,
      final @NotNull WebSessions sessions,
      final @NotNull Predicate<UUID> operator) {
    final @NotNull LuckPerms luckPerms = LuckPermsProvider.get();
    final @NotNull LuckPermsGrants grants =
        new LuckPermsGrants(config, sessions, luckPerms, operator);
    final @NotNull EventBus events = luckPerms.getEventBus();
    events.subscribe(plugin, NodeMutateEvent.class, grants::onNodes);
    events.subscribe(plugin, PostSyncEvent.class, _ -> grants.everyone.set(true));
    events.subscribe(plugin, PostNetworkSyncEvent.class, grants::onNetworkSync);
    config.platform().repeat(grants::refresh, REFRESH_TICKS, REFRESH_TICKS);
  }

  private static boolean has(
      final @NotNull CachedPermissionData data,
      final boolean operator,
      final @NotNull String node) {
    final @NotNull Tristate value = data.checkPermission(node);
    if (value != Tristate.UNDEFINED) {
      return value.asBoolean();
    }
    return switch (TaerraPermission.holders(node)) {
      case EVERYONE -> true;
      case OPERATORS -> operator;
      case NOBODY -> false;
    };
  }

  private void onNodes(final @NotNull NodeMutateEvent event) {
    if (event.getTarget() instanceof final @NotNull User user) {
      this.changed.add(user.getUniqueId());
    } else {
      this.everyone.set(true);
    }
  }

  private void onNetworkSync(final @NotNull PostNetworkSyncEvent event) {
    if (!event.didSyncOccur()) {
      return;
    }
    final @Nullable UUID user = event.getSpecificUserUniqueId();
    if (event.getType() == SyncType.SPECIFIC_USER && user != null) {
      this.changed.add(user);
    } else {
      this.everyone.set(true);
    }
  }

  private boolean online(final @NotNull UUID uuid) {
    return this.platform.server().getPlayerList().getPlayer(uuid) != null;
  }

  private void refresh() {
    grantLoaded();
    if (this.changed.isEmpty() && !this.everyone.get()) {
      return;
    }
    final @NotNull Set<UUID> due = new HashSet<>(this.changed);
    this.changed.removeAll(due);
    final @NotNull Set<UUID> accounts = this.sessions.accounts();
    if (this.everyone.getAndSet(false)) {
      due.addAll(accounts);
    }
    due.retainAll(accounts);
    due.removeIf(this::online);
    if (due.isEmpty()) {
      return;
    }
    final @NotNull List<CompletableFuture<User>> loads =
        due.stream().map(this.luckPerms.getUserManager()::loadUser).toList();
    CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new))
        .whenComplete((_, error) -> {
          if (error != null) {
            this.platform
                .logger()
                .log(Level.WARNING, "Failed to load permissions from LuckPerms", error);
          }
          loads.stream()
              .filter(load -> !load.isCompletedExceptionally())
              .map(CompletableFuture::join)
              .forEach(this.loaded::add);
        });
  }

  private void grantLoaded() {
    if (this.loaded.isEmpty()) {
      return;
    }
    final @NotNull Set<UUID> accounts = this.sessions.accounts();
    final @NotNull Map<UUID, Set<String>> granted = new HashMap<>();
    for (@Nullable User user = this.loaded.poll(); user != null; user = this.loaded.poll()) {
      final @NotNull UUID uuid = user.getUniqueId();
      if (!online(uuid) && accounts.contains(uuid)) {
        granted.put(uuid, grants(user));
      }
    }
    this.sessions.grant(granted);
  }

  private @NotNull Set<String> grants(final @NotNull User user) {
    final boolean operator = this.operator.test(user.getUniqueId());
    final @NotNull CachedPermissionData data =
        user.getCachedData()
            .getPermissionData(
                this.luckPerms.getContextManager().getStaticQueryOptions().toBuilder()
                    .option(OP, operator)
                    .build());
    return Stream.concat(
            WebGrants.nodes(this.config).filter(node -> has(data, operator, node)),
            operator ? Stream.of(WebGrants.OPERATOR) : Stream.empty())
        .collect(Collectors.toUnmodifiableSet());
  }
}
