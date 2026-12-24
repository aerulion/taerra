package net.aerulion.taerra.fabric;

import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.apache.logging.log4j.core.config.Configurator;
import org.jetbrains.annotations.NotNull;
import org.slf4j.LoggerFactory;

final class Slf4jHandler extends Handler {

  private static final @NotNull Logger LOGGER = Logger.getLogger("net.aerulion.taerra");

  static {
    LOGGER.setUseParentHandlers(false);
    LOGGER.addHandler(new Slf4jHandler());
    for (final @NotNull String library :
        List.of("org.eclipse.jetty", "io.javalin", "com.zaxxer.hikari")) {
      Configurator.setLevel(library, org.apache.logging.log4j.Level.WARN);
    }
  }

  private final org.slf4j.@NotNull Logger target = LoggerFactory.getLogger("TAERRA");

  static @NotNull Logger logger() {
    return LOGGER;
  }

  @Override
  public void publish(final @NotNull LogRecord entry) {
    final int level = entry.getLevel().intValue();
    final org.slf4j.event.@NotNull Level mapped =
        level >= Level.SEVERE.intValue()
            ? org.slf4j.event.Level.ERROR
            : level >= Level.WARNING.intValue()
                ? org.slf4j.event.Level.WARN
                : level >= Level.INFO.intValue()
                    ? org.slf4j.event.Level.INFO
                    : org.slf4j.event.Level.DEBUG;
    this.target.atLevel(mapped).setCause(entry.getThrown()).log("[TAERRA] " + entry.getMessage());
  }

  @Override
  public void flush() {}

  @Override
  public void close() {}
}
