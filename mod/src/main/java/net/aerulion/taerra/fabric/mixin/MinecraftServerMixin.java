package net.aerulion.taerra.fabric.mixin;

import net.aerulion.taerra.fabric.TaerraFabric;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {

  @Inject(method = "processPacketsAndTick", at = @At("RETURN"))
  private void taerra$ticked(final boolean sprinting, final @NotNull CallbackInfo info) {
    TaerraFabric.ticked();
  }
}
