package net.aerulion.taerra.fabric;

import com.mojang.serialization.JsonOps;
import java.util.Locale;
import java.util.function.Consumer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

record FabricChat(
    @NotNull Consumer<net.minecraft.network.chat.Component> chat, @NotNull Locale locale)
    implements Audience {

  static @NotNull FabricChat of(final @NotNull ServerPlayer player) {
    final @Nullable Locale locale = Translator.parseLocale(player.clientInformation().language());
    return new FabricChat(player::sendSystemMessage, locale == null ? Locale.US : locale);
  }

  static net.minecraft.network.chat.@NotNull Component vanilla(
      final @NotNull Component message, final @NotNull Locale locale) {
    return ComponentSerialization.CODEC
        .parse(
            JsonOps.INSTANCE,
            GsonComponentSerializer.gson()
                .serializeToTree(GlobalTranslator.render(message, locale)))
        .getOrThrow();
  }

  @Override
  public void sendMessage(final @NotNull Component message) {
    this.chat.accept(vanilla(message, this.locale));
  }
}
