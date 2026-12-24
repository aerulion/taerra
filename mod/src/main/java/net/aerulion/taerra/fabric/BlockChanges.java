package net.aerulion.taerra.fabric;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.aerulion.taerra.rendering.queue.WorldChanges;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;

record BlockChanges(
    @NotNull WorldChanges changes, @NotNull Map<ServerLevel, Set<BlockPos>> pending) {

  BlockChanges(final @NotNull WorldChanges changes) {
    this(changes, new HashMap<>());
  }

  void changed(final @NotNull ServerLevel level, final @NotNull BlockPos position) {
    this.pending.computeIfAbsent(level, _ -> new HashSet<>()).add(position.immutable());
  }

  void flush() {
    if (!this.pending.isEmpty()) {
      this.pending.forEach(this.changes::blocksChanged);
      this.pending.clear();
    }
  }
}
