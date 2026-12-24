package net.aerulion.taerra.rendering.source;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BiomeLookup {

  private final @NotNull Registry<Biome> registry;
  private final @NotNull Biome fallback;
  private final @NotNull Map<String, Biome> byName = new HashMap<>();

  public BiomeLookup(final @NotNull RegistryAccess registries) {
    super();
    this.registry = registries.lookupOrThrow(Registries.BIOME);
    final @Nullable Biome plains = this.registry.getValue(Biomes.PLAINS);
    this.fallback = plains == null ? this.registry.iterator().next() : plains;
  }

  @NotNull
  Biome fallback() {
    return this.fallback;
  }

  @NotNull
  Biome named(final @NotNull String name) {
    return this.byName.computeIfAbsent(
        name,
        key -> {
          final @Nullable Identifier id = Identifier.tryParse(key);
          final @Nullable Biome biome = id == null ? null : this.registry.getValue(id);
          return biome == null ? this.fallback : biome;
        });
  }
}
