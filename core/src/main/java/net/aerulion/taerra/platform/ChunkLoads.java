package net.aerulion.taerra.platform;

import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.FullChunkStatus;
import org.jetbrains.annotations.NotNull;

public record ChunkLoads(
    @NotNull Map<Long, FullChunkStatus> chunks,
    @NotNull Map<Long, Set<String>> tickets,
    int viewDistance,
    int simulationDistance) {}
