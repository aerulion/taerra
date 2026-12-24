package net.aerulion.taerra.fabric.mixin;

import net.aerulion.taerra.fabric.TaerraFabric;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkAccess.class)
abstract class ChunkAccessMixin {

  @Inject(method = "fillBiomes", at = @At("RETURN"))
  private void taerra$biomesChanged(
      final @NotNull BiomeResolver biomes, final @NotNull CallbackInfo info) {
    if ((Object) this instanceof final @NotNull LevelChunk chunk
        && chunk.getLevel() instanceof final @NotNull ServerLevel server) {
      TaerraFabric.biomesChanged(server, chunk.getPos());
    }
  }
}
