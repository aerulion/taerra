package net.aerulion.taerra.mod.gui.hud;

import net.aerulion.taerra.mod.map.MapIcons;
import net.aerulion.taerra.mod.navigation.Navigation;
import net.aerulion.taerra.mod.session.MapSession;
import net.aerulion.taerra.mod.util.Dimensions;
import net.aerulion.taerra.mod.util.Distances;
import net.aerulion.taerra.mod.web.WebMap;
import net.aerulion.taerra.mod.web.model.World;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;

public final class NavigationHud {

  private static final int TOP = 6;
  private static final int HEIGHT = 17;
  private static final int ARROW = 8;
  private static final int GAP = 3;
  private static final int PAD_X = 4;
  private static final int PAD_Y = 3;
  private static final float OPACITY = .4f;

  private final MapSession session;
  private final Navigation navigation;

  public NavigationHud(final MapSession session, final Navigation navigation) {
    this.session = session;
    this.navigation = navigation;
  }

  public @NotNull HudElement above(final @NotNull HudElement bossBars) {
    return new HudElement() {
      @Override
      public void update(final @NotNull DeltaTracker deltaTracker) {
        bossBars.update(deltaTracker);
      }

      @Override
      public void extractRenderState(final @NotNull GuiGraphicsExtractor graphics) {
        final boolean shown = draw(graphics);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, shown ? HEIGHT : 0);
        bossBars.extractRenderState(graphics);
        graphics.pose().popMatrix();
      }
    };
  }

  private boolean draw(final @NotNull GuiGraphicsExtractor graphics) {
    final Navigation.@Nullable Target target = this.navigation.target();
    final @Nullable LocalPlayer self = Minecraft.getInstance().player;
    if (target == null || self == null) {
      return false;
    }
    final @NotNull Font font = Minecraft.getInstance().font;
    final @NotNull String here = Dimensions.current();
    final double @Nullable [] at = target.in(here);
    final @NotNull MutableComponent text = Component.literal(target.label());
    if (at == null) {
      final @Nullable WebMap map = this.session.map();
      final @Nullable World world = map == null ? null : map.world(target.world());
      text.append(
          Component.translatable(
                  "taerra.navigation.elsewhere",
                  world == null ? target.world() : world.displayName())
              .withStyle(ChatFormatting.GRAY));
    } else {
      final float partialTick = graphics.deltaTracker().getGameTimeDeltaPartialTick(false);
      final @NotNull Vec3 position = self.getPosition(partialTick);
      final double dx = at[0] - position.x;
      final double dz = at[2] - position.z;
      text.append(
          Component.literal("  " + Distances.format(Math.hypot(dx, dz)))
              .withStyle(ChatFormatting.GRAY));
      if (!target.world().equals(here)) {
        text.append(
            Component.literal(" ")
                .append(Component.translatable("taerra.navigation.portal"))
                .withStyle(ChatFormatting.DARK_GRAY));
      }
      final double turn =
          Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - self.getViewYRot(partialTick));
      final int left = (graphics.guiWidth() - ARROW - GAP - font.width(text)) / 2;
      backdrop(graphics, left, ARROW + GAP + font.width(text));
      final @NotNull Matrix3x2fStack pose = graphics.pose();
      pose.pushMatrix();
      pose.translate(left + ARROW / 2f, TOP + ARROW / 2f);
      pose.rotate((float) turn);
      pose.translate(-ARROW / 2f, -ARROW / 2f);
      graphics.blitSprite(
          GuiPipeline.TEXTURED, MapIcons.decoration("player"), 0, 0, ARROW, ARROW, target.color());
      pose.popMatrix();
      graphics.text(font, text, left + ARROW + GAP, TOP, 0xFFFFFFFF, true);
      return true;
    }
    final int left = (graphics.guiWidth() - font.width(text)) / 2;
    backdrop(graphics, left, font.width(text));
    graphics.text(font, text, left, TOP, 0xFFFFFFFF, true);
    return true;
  }

  private static void backdrop(
      final @NotNull GuiGraphicsExtractor graphics, final int left, final int width) {
    final int color = Minecraft.getInstance().options.getBackgroundColor(OPACITY);
    final int x0 = left - PAD_X;
    final int x1 = left + width + PAD_X;
    final int y0 = TOP - PAD_Y;
    final int y1 = TOP + 8 + PAD_Y;
    graphics.fill(x0 + 1, y0, x1 - 1, y0 + 1, color);
    graphics.fill(x0, y0 + 1, x1, y1 - 1, color);
    graphics.fill(x0 + 1, y1 - 1, x1 - 1, y1, color);
  }
}
