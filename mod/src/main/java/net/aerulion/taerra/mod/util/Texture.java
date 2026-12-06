package net.aerulion.taerra.mod.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jetbrains.annotations.NotNull;

public record Texture(GpuTexture texture, GpuTextureView view) implements AutoCloseable {

  public static @NotNull Texture upload(final String label, final @NotNull NativeImage image) {
    try (image) {
      final @NotNull GpuDevice device = RenderSystem.getDevice();
      final @NotNull GpuTexture texture =
          device.createTexture(
              () -> label,
              GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
              GpuFormat.RGBA8_UNORM,
              image.getWidth(),
              image.getHeight(),
              1,
              1);
      final @NotNull GpuTextureView view = device.createTextureView(texture);
      image.writeToGpuTexture(device.createCommandEncoder(), texture);
      return new Texture(texture, view);
    }
  }

  @Override
  public void close() {
    this.view.close();
    this.texture.close();
  }
}
