package net.aerulion.taerra.command;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.builder.LiteralArgumentBuilder.literal;
import static com.mojang.brigadier.builder.RequiredArgumentBuilder.argument;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorldCommandsTest {

  @Test
  @DisplayName("a watched command keeps its result and reports only what succeeded")
  void reportsAfterSuccess() throws CommandSyntaxException {
    final @NotNull CommandDispatcher<Object> commands = new CommandDispatcher<>();
    commands.register(
        literal("fill")
            .then(
                argument("size", integer())
                    .executes(context -> {
                      if (getInteger(context, "size") < 0) {
                        throw new IllegalStateException();
                      }
                      return getInteger(context, "size");
                    })
                    .then(literal("hollow").executes(_ -> 7))));
    final @NotNull List<Integer> seen = new ArrayList<>();
    WorldCommands.after(
        commands.getRoot().getChild("fill"), context -> seen.add(getInteger(context, "size")));

    assertEquals(3, commands.execute("fill 3", this));
    assertEquals(7, commands.execute("fill 4 hollow", this));
    assertThrows(IllegalStateException.class, () -> commands.execute("fill -1", this));
    assertEquals(List.of(3, 4), seen);
  }
}
