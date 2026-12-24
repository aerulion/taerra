package net.aerulion.taerra.fabric.mixin;

import java.util.function.BooleanSupplier;
import net.aerulion.taerra.fabric.TaerraFabric;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {

  @Inject(method = "tickServer", at = @At("RETURN"))
  private void taerra$ticked(
      final @NotNull BooleanSupplier hasTime, final @NotNull CallbackInfo info) {
    TaerraFabric.ticked();
  }
}
