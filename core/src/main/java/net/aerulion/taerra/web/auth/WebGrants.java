package net.aerulion.taerra.web.auth;

import java.util.Arrays;
import java.util.stream.Stream;
import net.aerulion.taerra.config.TaerraConfig;
import net.aerulion.taerra.permission.TaerraPermission;
import org.jetbrains.annotations.NotNull;

public final class WebGrants {

  public static final @NotNull String MOD = "taerra.mod";
  public static final @NotNull String OPERATOR = "taerra.operator";

  private WebGrants() {
    super();
  }

  public static @NotNull Stream<String> nodes(final @NotNull TaerraConfig config) {
    return Stream.concat(
        config.webPermissions().stream(),
        Arrays.stream(TaerraPermission.values()).map(TaerraPermission::node));
  }
}
