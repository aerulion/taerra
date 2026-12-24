package net.aerulion.taerra.fabric.mixin;

import net.aerulion.taerra.fabric.TaerraFabric;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {

  @Shadow @Final private Level level;

  @Inject(method = "setBlockState", at = @At("RETURN"))
  private void taerra$changed(
      final @NotNull BlockPos position,
      final @NotNull BlockState state,
      final int flags,
      final @NotNull CallbackInfoReturnable<BlockState> result) {
    final @Nullable BlockState before = result.getReturnValue();
    if (before != null && this.level instanceof final @NotNull ServerLevel server) {
      TaerraFabric.blockChanged(server, position, before, state);
    }
  }
}
