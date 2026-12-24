package net.aerulion.taerra.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import net.aerulion.taerra.api.ApiProvider;
import net.aerulion.taerra.api.TaerraApi;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApiProviderTest {

  private static @NotNull TaerraApi api() {
    return (TaerraApi)
        Proxy.newProxyInstance(
            TaerraApi.class.getClassLoader(),
            new Class<?>[] {TaerraApi.class},
            (_, method, _) -> {
              throw new UnsupportedOperationException(method.getName());
            });
  }

  @Test
  @DisplayName("listeners get the API of every start, right away if it already runs")
  void everyStart() {
    final @NotNull Logger logger = Logger.getLogger("test");
    final @NotNull TaerraApi first = api();
    final @NotNull TaerraApi second = api();
    final @NotNull List<String> started = new ArrayList<>();
    assertThrows(IllegalStateException.class, TaerraApi::get);

    TaerraApi.onStart(api -> started.add(api == first ? "early first" : "early second"));
    TaerraApi.onStart(_ -> {
      throw new IllegalStateException("expected by the test");
    });
    ApiProvider.start(first, logger);
    TaerraApi.onStart(api -> started.add(api == first ? "late first" : "late second"));
    assertSame(first, TaerraApi.get());

    ApiProvider.stop(first);
    assertThrows(IllegalStateException.class, TaerraApi::get);
    ApiProvider.start(second, logger);
    ApiProvider.stop(first);
    assertSame(second, TaerraApi.get());
    ApiProvider.stop(second);

    assertEquals(List.of("early first", "late first", "early second", "late second"), started);
  }
}
